package gitlet;

import java.io.File;
import java.io.Serializable;

import static gitlet.Repository.CWD;

public class Blob implements Serializable {
    byte[] content;

    public Blob(File file) {
        content = Utils.readContents(file);
    }

    public Blob(String filename) {
        File file = Utils.join(CWD, filename);
        content = Utils.readContents(file);
    }

    public String saveBlob() {
        String blobUid = Utils.sha1(Utils.serialize(this));
        File objectDir = Utils.join(Repository.OBJECT_DIR, blobUid);
        Utils.writeObject(objectDir, this);
        return blobUid;
    }

    public byte[] getContent() {
        return content;
    }
}
