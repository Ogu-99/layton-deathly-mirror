package c;

import com.nttdocomo.device.StorageDevice;
import com.nttdocomo.fs.DoJaAccessToken;
import com.nttdocomo.fs.DoJaStorageService;
import com.nttdocomo.fs.File;
import com.nttdocomo.fs.Folder;

/** Files in the phone external-storage folder granted to this application. */
public final class ExternalStorage {
    // /ext0 is the phone external storage mount. The meaning of the token
    // arguments 4 and 8 is not recovered.
    private StorageDevice device = StorageDevice.getInstance("/ext0");
    private DoJaAccessToken accessToken = DoJaStorageService.getAccessToken(4, 8);
    private Folder folder;

    /** Return the named file, or null when the phone rejects the lookup. */
    public final File findFile(String name) {
        try {
            this.folder = this.device.getFolder(this.accessToken);
            return this.folder.getFile(name);
        } catch (Exception failure) {
            // Rough English: Loading failed. The original discards this text.
            new StringBuffer().append(name).append("読み込み失敗").append(failure).toString();
            return null;
        }
    }

    /** Delete the named file. Lookup and deletion failures are ignored. */
    public final void deleteFile(String name) {
        try {
            this.folder = this.device.getFolder(this.accessToken);
            this.folder.getFile(name).delete();
        } catch (Exception failure) {
            // The original game ignores a failed lookup or deletion.
        }
    }
}
