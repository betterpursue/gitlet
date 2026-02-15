package gitlet;

// TODO: any imports you need here

import java.io.File;
import java.io.Serializable;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a gitlet commit object.
 *  TODO: It's a good idea to give a description here of what else this Class
 *  does at a high level.
 *
 * @author TODO
 */

/**
 * Represents a node in the commit tree.
 * * <p> The Commit object stores:
 * 1. Metadata: Log message and timestamp.
 * 2. Ancestry: Reference(s) to parent commit(s) via SHA-1 strings.
 * 3. References: A mapping (TreeMap/HashMap) where keys are file names
 * and values are the SHA-1 hashes of the corresponding Blobs.
 * * <p> NOTE: The Commit object does NOT store the actual file contents.
 * It only stores references (hashes) to Blobs. If a file has not changed
 * between commits, this Commit simply points to the same Blob as its parent.
 *
 * @author [Your Name]
 */
public class Commit implements Serializable {
    /**
     * TODO: add instance variables here.
     *
     * List all instance variables of the Commit class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided one example for `message`.
     */

    /**
     * The message of this Commit.
     */
    private String message;

    /**
     * The timestamp of this Commit.
     */
    private Date timeStamp;

    /**
     * The parent Commit of this Commit (Here we use SHA-1 to represent the parent Commit).
     */
    private String firstParent;
    private String secondParent;

    /**
     * The files this Commit are tracking.
     * We use a map to represent it.I consider this to a map from file's name to a SHA-1 of file's blob.
     */
    private Map<String, String> tracking;

    public Commit(String message, String parent, Map<String, String> mapFromStaging) {
        this.message = message;
        this.firstParent = parent;
        this.secondParent = null;
        if (parent == null) {
            this.timeStamp = new Date(0);
        } else {
            this.timeStamp = new Date();
        }
        // 防御性拷贝：切断和外部的联系，保证 Commit 永远不可变
        this.tracking = new HashMap<>(mapFromStaging);
    }

    public Commit(String message, String parent) {
        this.message = message;
        this.firstParent = parent;
        this.secondParent = null;
        if (parent == null) {
            this.timeStamp = new Date(0);
        } else {
            this.timeStamp = new Date();
        }
        this.tracking = new HashMap<>();
    }

    public Commit(String message, String firstParent, String secondParent, Map<String, String> map) {
        this.message = message;
        this.firstParent = firstParent;
        this.secondParent = secondParent;
        this.timeStamp = new Date();
        this.tracking = map;
    }

//    public void setTracking(Map<String, String> newTracking) {
//        this.tracking = newTracking;
//    }

    public String saveCommit() {
        String commitUid = Utils.sha1(Utils.serialize(this));
        File object = Utils.join(Repository.OBJECT_DIR, commitUid);//error here ,needed to fix bugs!!
        Utils.writeObject(object, this);
        return commitUid;
    }

    public void remove() {

    }

    public Map<String, String> getTracking() {
        return new HashMap<>(tracking);
    }

    public Date getTimeStamp() {
        return this.timeStamp;
    }

    public String getMessage() {
        return this.message;
    }

    public String getParent() {
        return this.firstParent;
    }

    public String getSecondParent() {
        return this.secondParent;
    }

    public boolean hasSecondParent() {
        return !(this.secondParent == null);
    }

    /* TODO: fill in the rest of this class. */
}
