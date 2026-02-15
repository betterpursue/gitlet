package gitlet;

import java.io.Serializable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class StagingArea implements Serializable {
    private Map<String, String> added;
    private Set<String> removed;

    public StagingArea() {
        added = new HashMap<>();
        removed = new HashSet<>();
    }

    public void add(String filename, String blob) {
        added.put(filename, blob);
    }

    public void remove(String filename) {
        removed.add(filename);
    }

    public Map<String, String> getAdded() {
        return added;
    }

    public Set<String> getRemoved() {
        return removed;
    }

    public void clear() {
        added = new HashMap<>();
        removed = new HashSet<>();
    }

    public void printAdded() {
        for (String key : added.keySet()) {
            System.out.println(key);
        }
    }
}
