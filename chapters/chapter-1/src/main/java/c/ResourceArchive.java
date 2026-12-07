package c;

import com.nttdocomo.ui.Image;
import com.nttdocomo.ui.MediaImage;
import com.nttdocomo.ui.MediaManager;
import com.nttdocomo.ui.MediaSound;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.microedition.io.Connector;

/**
 * A scene's loaded images, sounds and data from the packed chapter archives.
 *
 * Loading replaces the previous batch. Images and sounds belong to this
 * archive and are disposed by release. Raw byte arrays need no disposal.
 */
public final class ResourceArchive extends ResourcePaths {
    private static ResourceIndex[] indexes;
    private static int currentArchiveIndex;
    private final List<LoadedResource> loadedResources = new ArrayList<>();

    static {
        initializePaths();
    }

    /** Return the shared array of archive root URLs. */
    public static String[] getArchiveRoots() {
        return archiveRoots;
    }

    /**
     * Replace this archive's batch with the requested resources.
     *
     * Duplicate names retain separate loaded objects. Lookups return the
     * first one. Return false if the indexes are not loaded, a name is
     * missing or reading fails. A failed batch releases its objects. The
     * load also changes the shared {@link #getCurrentArchiveIndex} value.
     */
    public boolean load(String[] names) {
        release();
        currentArchiveIndex = -1;
        try {
            int[] owners = findArchiveOwners(names);
            for (int archive = 0; archive < indexes.length; archive++) {
                byte[] packed = null;
                for (int request = 0; request < names.length; request++) {
                    if (owners[request] != archive) {
                        continue;
                    }

                    currentArchiveIndex = archive;
                    if (packed == null) {
                        packed = readResourceBytes(archiveRoots[archive] + dataFileName);
                    }

                    int entry = indexes[archive].find(names[request]);
                    byte[] bytes = indexes[archive].extract(packed, entry);
                    loadedResources.add(decode(names[request], bytes));
                }
            }

            currentArchiveIndex = -1;
            return true;
        } catch (Exception error) {
            error.printStackTrace(System.err);
            release();
            return false;
        }
    }

    private static int[] findArchiveOwners(String[] names) throws IOException {
        if (indexes == null) {
            throw new IOException("Resource indexes have not been loaded.");
        }

        int[] owners = new int[names.length];
        for (int request = 0; request < names.length; request++) {
            owners[request] = -1;
            for (int archive = 0; archive < indexes.length; archive++) {
                if (indexes[archive] != null && indexes[archive].find(names[request]) >= 0) {
                    owners[request] = archive;
                    break;
                }
            }
            if (owners[request] == -1) {
                throw new FileNotFoundException(names[request]);
            }
        }

        return owners;
    }

    private static LoadedResource decode(String name, byte[] bytes) throws IOException {
        // Keep the original substring classification for archived filenames.
        if (name.contains(".gif") || name.contains(".jpg")) {
            MediaImage media = MediaManager.getImage(bytes);
            media.use();
            return new LoadedResource(name, media.getImage());
        }
        if (name.contains(".mld")) {
            MediaSound sound = MediaManager.getSound(bytes);
            sound.use();
            return new LoadedResource(name, sound);
        }
        if (name.contains(".dat")) {
            return new LoadedResource(name, bytes);
        }

        throw new IOException("Unsupported resource type: " + name);
    }

    /** Dispose every loaded image and sound, then forget the batch. */
    public void release() {
        for (LoadedResource resource : loadedResources) {
            if (resource.value() instanceof Image image) {
                image.dispose();
            } else if (resource.value() instanceof MediaSound sound) {
                sound.dispose();
            }
        }

        loadedResources.clear();
    }

    private Object findLoaded(String name) {
        for (LoadedResource resource : loadedResources) {
            if (resource.name().equals(name)) {
                return resource.value();
            }
        }

        return null;
    }

    /** Return a loaded image, or null when the batch does not contain it. */
    public Image image(String name) {
        return (Image) findLoaded(name);
    }

    /** Return a loaded sound, or null when the batch does not contain it. */
    public MediaSound sound(String name) {
        return (MediaSound) findLoaded(name);
    }

    /** Return loaded data bytes, or null if the name is absent. */
    public byte[] data(String name) {
        return (byte[]) findLoaded(name);
    }

    /**
     * Load the indexes and shared interface resources before the title.
     *
     * Return 1 when ready. Return -4 on failure. The startup scene negates
     * the failure result to pick system dialog 4, the microSD read error.
     */
    public static int loadIndexesAndCommonAssets() {
        if (loadIndexes() < 0) {
            return -4;
        }

        return GameCanvas.getInstance().loadCommonAssets() ? 1 : -4;
    }

    /** Load each configured index. Return the index count or -4 on failure. */
    static int loadIndexes() {
        indexes = new ResourceIndex[archiveRoots.length];
        for (currentArchiveIndex = 0; currentArchiveIndex < archiveRoots.length; currentArchiveIndex++) {
            try {
                byte[] bytes = readResourceBytes(archiveRoots[currentArchiveIndex] + indexFileName);
                indexes[currentArchiveIndex] = ResourceIndex.parse(bytes);
            } catch (Exception error) {
                error.printStackTrace(System.err);
                return -4;
            }
        }

        return indexes.length;
    }

    /**
     * Return the archive index in use, shared by all instances.
     *
     * While indexes load it is the index being read. It equals the archive
     * count after every index loads. A batch load sets -1 at its start and
     * again on success. A failure leaves the index of the archive being read.
     * A batch that fails before it reads an archive leaves -1.
     */
    public static int getCurrentArchiveIndex() {
        return currentArchiveIndex;
    }

    /**
     * Ask external storage to delete the files of the archive that failed.
     *
     * The file names join the archive root with {@code .h}, the index name
     * and the data name. Nothing happens when no archive index is current.
     * Deletion failures are ignored.
     */
    public static void deleteFailedArchiveFiles() {
        if (currentArchiveIndex < 0 || currentArchiveIndex >= archiveRoots.length) {
            return;
        }

        ExternalStorage storage = new ExternalStorage();
        String root = archiveRoots[currentArchiveIndex];
        storage.deleteFile(root + ".h");
        storage.deleteFile(root + indexFileName);
        storage.deleteFile(root + dataFileName);
    }

    private static byte[] readResourceBytes(String location) throws IOException {
        try (InputStream stream = Connector.openInputStream(location)) {
            return stream.readAllBytes();
        }
    }

    private record LoadedResource(String name, Object value) {
    }
}
