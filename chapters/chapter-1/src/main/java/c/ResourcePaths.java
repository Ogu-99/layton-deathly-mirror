package c;

/** Locate the index and packed resources on the chapter classpath. */
abstract class ResourcePaths {
    protected static String[] archiveRoots = null;
    protected static String indexFileName = "";
    protected static String dataFileName = "";

    protected static void initializePaths() {
        // 0.dat contains names and offsets into the single 1.dat archive.
        archiveRoots = new String[]{"resource:///tbl/"};
        indexFileName = "0.dat";
        dataFileName = "1.dat";
    }
}
