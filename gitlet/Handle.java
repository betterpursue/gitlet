package gitlet;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static gitlet.Repository.*;

/**
 * This class is defined for doing some operations like init,add,commit,etc.
 */
public class Handle {
    public static void init() {
        /** Working Directory */
        File CWD = Repository.CWD;
        /** Hiding Directory (.gitlet) */
        File gitlet = GITLET_DIR;
        if (gitlet.exists()) {
            System.out.println("Gitlet version-control system already exists in the current directory.");
            return;
        } else {
            Repository.setupPersistence();
            Commit commit = new Commit("initial commit", null);
            commit.saveCommit();
            File initial = Utils.join(GITLET_DIR, "ref", "heads", "master");
            Utils.writeContents(initial, Utils.sha1(Utils.serialize(commit)));
            File branch = Utils.join(GITLET_DIR, "HEAD");
            if (branch.exists()) {
                Utils.writeContents(branch, "master");
            }
        }
    }

    /**
     * This method is used for command "java gitlet.Main add <filename>",it can put file into staging area
     * If the file has been put into,then it will be overwritten.
     * If the file is all the same with the tracking one.Then there has two status:
     * one is the file has been put into staging area ,we should delete it.
     * the other is the file is not in the staging area,then we do nothing.
     * the last one is the file has been put into stagingarea.removed.we should delete the file in removed.
     *
     * @param filename
     */
    public static void add(String filename) {
        File addFile = Utils.join(Repository.CWD, filename);
//        System.out.println(addFile);
        if (!addFile.exists()) {
            System.out.println("File does not exist");
            return;
        }
        Blob blob = new Blob(addFile);
        String blobHash = Utils.sha1(Utils.serialize(blob));
        File index = Utils.join(GITLET_DIR, "index");
        Commit headCommit = getHeadCommit();
        Map<String, String> tracking = headCommit.getTracking();
        StagingArea area = Utils.readObject(index, StagingArea.class);
        // 3. 【核心逻辑修正】
        // 先看文件名在不在当前 Commit 里
        String currentHashInCommit = tracking.get(filename);

        // 判读：文件是否回退到了和当前 Commit 一样的状态？
        if (currentHashInCommit != null && currentHashInCommit.equals(blobHash)) {
            // 如果文件内容变回去了：
            // 1. 从暂存区添加列表里移除 (如果之前 add 过修改版)
            area.getAdded().remove(filename);
            // 2. 从暂存区删除列表里移除 (如果之前 rm 过) <-- 你漏了这一步
            area.getRemoved().remove(filename);
        } else {
            // 如果文件是新的，或者是修改过的：
            // 1. 加入暂存区
            area.add(filename, blobHash);
            // 2. 存 Blob (只有真正需要 add 时才存，节省空间)
            blob.saveBlob();
            // 3. 撤销之前的删除操作 (如果存在)
            area.getRemoved().remove(filename);
        }

        // 4. 写回暂存区
        Utils.writeObject(index, area);
//        for (String hash : tracking.values()) {
//            if (hash.equals(blobHash)) {
//                Map<String, String> added = area.getAdded();
//                for (String addedfile : added.keySet()) {
//                    if (addedfile.equals(filename)) {
//                        added.remove(addedfile);
//                        return;
//                    }
//                }
//                return;
//            }
//        }
//        area.add(filename, blobHash);
//        Utils.writeObject(index, area);
//        blob.saveBlob();
    }

    /**
     * This method is used for the command "java gitlet.Main commit "im String." "
     */
    public static void commit(String message) {
        // 0. 【Failure Case 1】检查提交信息是否为空
        if (message == null || message.trim().isEmpty()) {
            System.out.println("Please enter a commit message."); // CS61B 要求
            return; // 或者 System.exit(0);
        }
        /** 这是暂存区文件，该文件存储着暂存区对象 */
        File index = Utils.join(GITLET_DIR, "index");
        if (index.exists()) {
            StagingArea area = Utils.readObject(index, StagingArea.class);
            Map<String, String> added = area.getAdded();//这是待添加的文件群
            Set<String> removed = area.getRemoved();//这是待删除的文件群
            // 0. 【Failure Case 2】检查是否有变更
            if (added.isEmpty() && removed.isEmpty()) {
                System.out.println("No changes added to the commit."); // CS61B 要求
                return; // 或者 System.exit(0);
            }
            File HEAD = Utils.join(GITLET_DIR, "ref", "heads");//头指针的文件夹路径
            File Branch = Utils.join(GITLET_DIR, "HEAD");//存储当前分支的文件
            String branch = null;
            if (Branch.exists()) {
                branch = Utils.readContentsAsString(Branch).trim();
            }
            /** 头指针指向的文件 */
            File HeadFile = Utils.join(HEAD, branch);
            String parentUid = null;
            if (HeadFile.exists()) {
                parentUid = Utils.readContentsAsString(HeadFile).trim();
            }
            File parentCommitFile = Utils.join(OBJECT_DIR, parentUid);
            Commit parentCommit = Utils.readObject(parentCommitFile, Commit.class);
            Map<String, String> newTracking = new HashMap<>(parentCommit.getTracking());
            for (Map.Entry<String, String> entry : added.entrySet()) {
                newTracking.put(entry.getKey(), entry.getValue());
            }
            for (String fileName : removed) {
                newTracking.remove(fileName);
            }
            Commit newCommit = new Commit(message, parentUid, newTracking);
            String commitUid = newCommit.saveCommit();
            Utils.writeContents(HeadFile, commitUid);
            area.clear();
            Utils.writeObject(index, area);
        }
    }


    /**
     * This method is used to print log
     */
    public static void log() {
        Commit headCommit = getHeadCommit();
        File object = OBJECT_DIR;
        String parent = headCommit.getParent();
        Commit current = headCommit;
        File branchDir = Utils.join(GITLET_DIR, "HEAD");
        String branch = Utils.readContentsAsString(branchDir).trim();
        File head = Utils.join(GITLET_DIR, "ref", "heads", branch);
        String headCommitHash = Utils.readContentsAsString(head).trim();
        printACommit(headCommitHash, current);
        if (current.getParent() != null) {
            System.out.println();
        }
        while (current.getParent() != null) {
            parent = current.getParent();
            File file = Utils.join(object, parent);
            Commit newCommit = Utils.readObject(file, Commit.class);
            printACommit(parent, newCommit);
            current = newCommit;
            if (current.getParent() != null) {
                System.out.println();
            }
        }
    }

    /**
     * This method is used for printing all the commit.
     */
    public static void globalLog() {
        File objects = OBJECT_DIR;
        List<String> commits = Utils.plainFilenamesIn(objects);
        for (String name : commits) {
            File commit = Utils.join(objects, name);
            try {
                Commit c = Utils.readObject(commit, Commit.class);
                printACommit(name, c);
                if (c.getParent() != null) {
                    System.out.println();
                }
            } catch (Exception e) {
                continue;
            }
        }
    }

    /**
     * This method is used to print commits that has the same message with message.
     *
     * @param message
     */
    public static void find(String message) {
        File objects = OBJECT_DIR;
        List<String> commits = Utils.plainFilenamesIn(objects);
        boolean found = false;
        for (String name : commits) {
            File commit = Utils.join(objects, name);
            try {
                Commit c = Utils.readObject(commit, Commit.class);
                if (c.getMessage().equals(message)) {
                    System.out.println(name);
                    found = true;
                }
            } catch (Exception e) {
                continue;
            }
        }
        if (!found) {
            System.out.println("Found no commit with that message.");
        }
    }

    /* This method is used to remove the file from the staging araa(added).*/
    public static void rm(String filename) {
        File index = getIndex();
        StagingArea area = Utils.readObject(index, StagingArea.class);

        // 1. 获取当前 Commit 的跟踪列表
        Commit headCommit = getHeadCommit(); // 使用你之前写好的 helper
        Map<String, String> currentTracking = headCommit.getTracking();

        boolean isStaged = area.getAdded().containsKey(filename);
        boolean isTracked = currentTracking.containsKey(filename);

        // 【Failure Case】既没暂存，也没跟踪
        if (!isStaged && !isTracked) {
            System.out.println("No reason to remove the file.");
            return; // 或者 System.exit(0);
        }

        // 2. 逻辑 A: 如果暂存了，就取消暂存
        if (isStaged) {
            area.getAdded().remove(filename);
//            area.printAdded();
        }

        // 3. 逻辑 B: 如果被跟踪了，就标记为移除，并删除物理文件
        if (isTracked) {
            area.getRemoved().add(filename);

            File targetFile = Utils.join(Repository.CWD, filename);
            if (targetFile.exists()) {
                // Utils.restrictedDelete 是 CS61B 提供的安全删除方法
                Utils.restrictedDelete(targetFile);
            }
        }

        // 4. 【关键】持久化：写回硬盘
        Utils.writeObject(index, area);
    }

    /**
     * This method is used to print the current status.
     */
    public static void status() {
        // 1.print branches
        System.out.println("=== Branches ===");
        File branch = Utils.join(GITLET_DIR, "ref", "heads");
        List<String> branchName = Utils.plainFilenamesIn(branch);
        File currentBranchFile = Utils.join(GITLET_DIR, "HEAD");
        Set<String> sortedBranches = new TreeSet<>(branchName);
        for (String name : sortedBranches) {
            if (name.equals(Utils.readContentsAsString(currentBranchFile).trim())) {
                System.out.println("*" + name);
            } else {
                System.out.println(name);
            }
        }
        System.out.println();

        // 2.print staged files
        System.out.println("=== Staged Files ===");
        File stagingAreaFile = Utils.join(GITLET_DIR, "index");
        StagingArea stagingArea = Utils.readObject(stagingAreaFile, StagingArea.class);
        Map<String, String> added = stagingArea.getAdded();
        Set<String> sortedStaged = new TreeSet<>(added.keySet());
        for (String key : sortedStaged) {
            System.out.println(key);
        }
        System.out.println();

        // 3.print removed files
        System.out.println("=== Removed Files ===");
        Set<String> removed = stagingArea.getRemoved();
        Set<String> sortedRemoved = new TreeSet<>(removed);
        for (String filename : sortedRemoved) {
            System.out.println(filename);
        }
        System.out.println();

        // 4.print modifications not staged for commit
        System.out.println("=== Modifications Not Staged For Commit ===");
        // 工作目录
        File working = CWD;
        Commit currentCommit = getHeadCommit();
        //  【关键】构建全集 (使用 TreeSet 自动排序)
        Set<String> filenames = new TreeSet<>();
        // A. 加入工作目录文件
        List<String> cwdFiles = Utils.plainFilenamesIn(working);
        if (cwdFiles != null) {
            filenames.addAll(cwdFiles);
        }
        // B. 加入暂存区文件
        filenames.addAll(sortedStaged);
        // C. 加入已追踪文件
        filenames.addAll(currentCommit.getTracking().keySet());

        for (String filename : filenames) {
            //a.在当前提交中被追踪，在工作目录中已更改，但未暂存。
            if (currentCommit.getTracking().containsKey(filename) && !stagingArea.getAdded().containsKey(filename)) {
                File blobPath = Utils.join(CWD, filename);
                if (blobPath.exists()) {
                    Blob blobInWdir = new Blob(filename);
                    String currentBlobHash = currentCommit.getTracking().get(filename);
                    if (!Utils.sha1(Utils.serialize(blobInWdir)).equals(currentBlobHash)) {
                        System.out.println(filename + " (modified)");
                    }
                } else if (stagingArea.getRemoved().contains(filename)) {
                    continue;
                }
                //d.未暂存删除，但在当前提交中已被跟踪，并已从工作目录中删除。
                else {
                    System.out.println(filename + " (deleted)");
                }
            }
            //b.已暂存待添加，但内容与工作目录中的不同
            if (stagingArea.getAdded().containsKey(filename)) {
                String addedBlobHash = stagingArea.getAdded().get(filename);
                File blobPath = Utils.join(CWD, filename);
                if (blobPath.exists()) {
                    Blob blobInWdir = new Blob(filename);
                    if (!Utils.sha1(Utils.serialize(blobInWdir)).equals(addedBlobHash)) {
                        System.out.println(filename + " (modified)");
                    }
                }//c.已暂存待添加，但在工作目录中已删除
                else {
                    System.out.println(filename + " (deleted)");
                }
            }
        }
        System.out.println();
        // 5.print untracked files(指存在于工作目录中，但未被暂存添加或跟踪的文件。这包括已被暂存删除但随后在没有 Gitlet知晓的情况下重新创建的文件)
        System.out.println("=== Untracked Files ===");
        List<String> fileInWdir = Utils.plainFilenamesIn(working);
        Set<String> sortedFileInWdir = new TreeSet<>(fileInWdir);
        for (String filename : sortedFileInWdir) {
            // 状态检查
            boolean isStagedForAddition = stagingArea.getAdded().containsKey(filename);
            boolean isTracked = currentCommit.getTracking().containsKey(filename);
            boolean isStagedForRemoval = stagingArea.getRemoved().contains(filename);

            // 核心判断逻辑

            // 如果它已经被 add 了，那它肯定是 Staged，绝不是 Untracked
            if (isStagedForAddition) {
                continue;
            }

            // 情况 A: 纯粹的新文件 (既没暂存，也没跟踪)
            if (!isTracked) {
                System.out.println(filename);
            }
            // 情况 B: "死而复生"的文件 (虽然被跟踪了，但是被标记移除了，现在又在硬盘出现了)
            else if (isStagedForRemoval) {
                System.out.println(filename);
            }
        }
    }

    public static void checkout(String filename) {
        //将文件在头提交中的版本取出，并放入工作目录，如果已有文件，则覆盖原有文件。新版本的文件不会被暂存。
        Commit headCommit = getHeadCommit();
        String blobHash = headCommit.getTracking().get(filename);
        // 【Failure Case】如果当前 Commit 里根本没跟踪这个文件，报错并退出
        if (blobHash == null) {
            System.out.println("File does not exist in that commit.");
            return;
        }
        File blobFile = Utils.join(OBJECT_DIR, blobHash);
        Blob blob = Utils.readObject(blobFile, Blob.class);
        File fileInWorkingDir = Utils.join(CWD, filename);
        Utils.writeContents(fileInWorkingDir, blob.getContent());
    }

    public static void checkout(String commitId, String filename) {
        File commitDir = Utils.join(OBJECT_DIR, commitId);
        if (!commitDir.exists()) {
            System.out.println("No commit with that id exists.");
            System.exit(0);
        }
        Commit commit = Utils.readObject(commitDir, Commit.class);
        String blobHash = commit.getTracking().get(filename);
        if (blobHash == null) {
            System.out.println("File does not exist in that commit.");
            System.exit(0);
        }
        File blobFile = Utils.join(OBJECT_DIR, blobHash);
        Blob blob = Utils.readObject(blobFile, Blob.class);
        File fileInWorkingDir = Utils.join(CWD, filename);
        Utils.writeContents(fileInWorkingDir, blob.getContent());
    }

    public static void checkoutBranch(String branchname) {
        //将给定分支的头部提交中的所有文件取出，并放入工作目录，如果已有文件，则覆盖原有文件。此外，在此命令结束时，给定的分支将被视为当前分支（HEAD）。
        // 在已检出分支中但未在检出分支中存在的文件将被删除。暂存区将被清空，除非检出分支就是当前分支（见下方的失败情况）
        //0.当前分支就是已检出分支（a） || 已检出分支不存在（b） ||当前分支中有未跟踪的工作文件（c）
        String currentBranch = Utils.readContentsAsString(Utils.join(GITLET_DIR, "HEAD")).trim();
        File targetBranchFile = Utils.join(GITLET_DIR, "ref", "heads", branchname);
        //a
        if (!targetBranchFile.exists()) {
            System.out.println("No such branch exists.");
            return;
        }
        //b
        if (currentBranch.equals(branchname)) {
            System.out.println("No need to checkout the current branch.");
            return;
        }

        //1.找到目标分支的最新提交：
        Commit commit = getTargetCommit(branchname);
        //c
        checkoutAllFiles(commit);
        //更新HEAD指针
        Utils.writeContents(Utils.join(GITLET_DIR, "HEAD"), branchname);
    }

    /**
     * This method is used to create a new branch.
     *
     * @param name
     */
    public static void branch(String name) {
        //找到存储分支的文件夹
        File branchDir = Utils.join(GITLET_DIR, "ref", "heads");
        //找到当前头指针指向的提交
        File headFile = Utils.join(GITLET_DIR, "HEAD");
        String headBranch = Utils.readContentsAsString(headFile).trim();
        File headCommitHashFile = Utils.join(GITLET_DIR, "ref", "heads", headBranch);
        String headCommitHash = Utils.readContentsAsString(headCommitHashFile).trim();
        //创建一个新文件，这个文件就是我们的新分支
        File newBranch = Utils.join(branchDir, name);
        if (newBranch.exists()) {
            System.out.println("A branch with that name already exists.");
        } else {
            Utils.writeContents(newBranch, headCommitHash);
        }
    }

    /**
     * This method is used to delete the branch pointer.When this method is called,only the pointer will be deleted.
     *
     * @param name
     */
    public static void rmBranch(String name) {
        //找到分支指针
        File branchFile = Utils.join(GITLET_DIR, "ref", "heads", name);
        if (!branchFile.exists()) {
            System.out.println("A branch with that name does not exist.");
            System.exit(0);
        }
        //找到当前分支
        File currentBranchFile = Utils.join(GITLET_DIR, "HEAD");
        if (Utils.readContentsAsString(currentBranchFile).trim().equals(name)) {
            System.out.println("Cannot remove the current branch.");
            System.exit(0);
        }
        branchFile.delete();
    }

    /**
     * This method is used to check out arbitrary commit.When this method is called,essentially the Head pointer will move.
     *
     * @param id
     */
    public static void reset(String id) {
        //找到目标提交
        File targetCommitPath = Utils.join(OBJECT_DIR, id);
        if (!targetCommitPath.exists()) {
            System.out.println("No commit with that id exists.");
            System.exit(0);
        }
        Commit targetCommit = Utils.readObject(targetCommitPath, Commit.class);
        checkoutAllFiles(targetCommit);
        //找到要改变的头指针
        File currentBranchFile = Utils.join(GITLET_DIR, "HEAD");
        File headFile = Utils.join(GITLET_DIR, "ref", "heads", Utils.readContentsAsString(currentBranchFile).trim());
        Utils.writeContents(headFile, id);
    }

    public static void merge(String name) {

        boolean isConflicted = false;
        //1.分支不存在
        File branchFile = Utils.join(GITLET_DIR, "ref", "heads", name);
        if (!branchFile.exists()) {
            System.out.println("A branch with that name does not exist.");
            System.exit(0);
        }
        //2.给定分支是当前分支
        if (name.equals(getCurrentBranchName())) {
            System.out.println("Cannot merge a branch with itself.");
            System.exit(0);
        }
        //3.当前暂存区非空
        File index = getIndex();
        StagingArea area = Utils.readObject(index, StagingArea.class);
        if (!area.getRemoved().isEmpty() || !area.getAdded().isEmpty()) {
            System.out.println("You have uncommitted changes.");
            System.exit(0);
        }
        //4.合并会覆盖或删除当前工作区里未被追踪的文件
        Commit targetCommit = getTargetCommit(name);
        hasUntracked(targetCommit);
        //首先标记一下头指针指向的分支
        Set<String> splits = markHeadBranch();
        //找到分裂点
        String split = getSplit(splits, name);
        //这里我们先解决头指针和给定分支是同一个分支的情况
        //1.HEAD < BRANCH
        if (split.equals(getHeadCommitHash())) {
            checkoutBranch(name);
            System.out.println("Current branch fast-forwarded.");
            System.exit(0);
        } //2.HEAD > BRANCH
        else if (split.equals(Utils.readContentsAsString(branchFile).trim())) {
            System.out.println("Given branch is an ancestor of the current branch.");
            System.exit(0);
        }
        //接着我们解决头指针和给定分支在不同分支的情况
        Commit headCommit = getHeadCommit();
        Commit splitCommit = getCommitByHash(split);
        Map<String, String> targetMap = targetCommit.getTracking();
        Map<String, String> headMap = headCommit.getTracking();
        Map<String, String> splitMap = splitCommit.getTracking();
        Set<String> allFiles = new HashSet<>();
        allFiles.addAll(targetMap.keySet());
        allFiles.addAll(headMap.keySet());
        allFiles.addAll(splitMap.keySet());
        String branchCommitHash = Utils.readContentsAsString(branchFile).trim();
        for (String file : allFiles) {
            String targetHash = targetMap.get(file);
            String headHash = headMap.get(file);
            String splitHash = splitMap.get(file);
            //1.保持不变
            //SPLIT和给定分支一致（即要么都有且未修改，要么都没有）|| 给定分支和HEAD一致。
            if (isSame(targetHash, splitHash) || isSame(targetHash, headHash)) {
                continue;
            }
            //2.自动接纳给定分支的修改
            else if (isSame(headHash, splitHash)) {
                //HEAD和SPLIT都没有，但是给定分支有
                if (headHash == null) {
                    if (targetHash != null) {
                        checkout(branchCommitHash, file);
                        add(file);
                    }
                }//HEAD和SPLIT都有且一致，给定分支若没有，则rm，若有且修改，则add。
                else {
                    if (targetHash == null) {
                        rm(file);
                    } else {
                        checkout(branchCommitHash, file);
                        add(file);
                    }
                }
            }
            //3.冲突
            else {
                File conflictFile = Utils.join(CWD, file);
                Utils.writeContents(conflictFile, createConflictString(headHash, targetHash));
                add(file);
                isConflicted = true;
            }
        }
        //合并完成后，创建一个新的提交
        Map<String, String> map = new HashMap<>(headMap);
        area = Utils.readObject(index, StagingArea.class);
        for (Map.Entry<String, String> entry : area.getAdded().entrySet()) {
            map.put(entry.getKey(), entry.getValue());
        }
        for (String deleteFile : area.getRemoved()) {
            map.remove(deleteFile);
        }
        Commit newCommit = new Commit("Merged " + name + " into " + getCurrentBranchName() + ".", getHeadCommitHash(), Utils.readContentsAsString(branchFile).trim(), map);
        if (isConflicted) {
            System.out.println("Encountered a merge conflict.");
        }
        File HeadFile = Utils.join(GITLET_DIR, "ref", "heads", getCurrentBranchName());
        String commitUid = newCommit.saveCommit();
        Utils.writeContents(HeadFile, commitUid);
        area.clear();
        Utils.writeObject(index, area);


//        if (headCommit.getTracking().equals(splitCommit.getTracking())) {
//            if (targetSet.size() < set.size()) {
//                Set<String> temp = new HashSet<>(set);
//                temp.removeAll(targetSet);
//                for (String filename : temp) {
//                    rm(filename);
//                }
//            } else {
//                for (String filename : targetCommit.getTracking().keySet()) {
//                    add(filename);
//                }
//            }
//        }
    }


    /**
     * This method is used to get the object Commit which is pointed by the head pointer.
     */
    private static Commit getHeadCommit() {
        File branchDir = Utils.join(GITLET_DIR, "HEAD");
        String branch = Utils.readContentsAsString(branchDir).trim();
        File head = Utils.join(GITLET_DIR, "ref", "heads", branch);
        String headCommitHash = Utils.readContentsAsString(head).trim();
        File commitDir = Utils.join(OBJECT_DIR, headCommitHash);
        Commit result = Utils.readObject(commitDir, Commit.class);
        return result;
    }

    public static StagingArea getStagingArea() {
        File index = getIndex();
        return Utils.readObject(index, StagingArea.class);
    }

    private static Commit getTargetCommit(String branchName) {
        File targetBranch = Utils.join(GITLET_DIR, "ref", "heads", branchName);
        String commitHash = Utils.readContentsAsString(targetBranch).trim();
        File commitDir = Utils.join(OBJECT_DIR, commitHash);
        Commit commit = Utils.readObject(commitDir, Commit.class);
        return commit;
    }

    private static Commit getCommitByHash(String hash) {
        File commitFile = Utils.join(OBJECT_DIR, hash);
        Commit result = Utils.readObject(commitFile, Commit.class);
        return result;
    }

    /**
     * This method returns the file index,which contains the staging area instance.
     */
    private static File getIndex() {
        File index = Utils.join(GITLET_DIR, "index");
        return index;
    }

    private static void printACommit(String hash, Commit c) {
        System.out.println("===");
        System.out.println("commit " + hash);
        Date commitDate = c.getTimeStamp();
        String formattedDate = String.format(Locale.US, "Date: %1$ta %1$tb %1$te %1$tT %1$tY %1$tz", commitDate);
        System.out.println(formattedDate);
        System.out.println(c.getMessage());
    }

    /**
     * This method is used to check out if the current branch has some untracked files or not.
     *
     * @param commit : This is the targerCommit we want to go.
     */
    private static void hasUntracked(Commit commit) {
        String branchName = Utils.readContentsAsString(Utils.join(GITLET_DIR, "HEAD")).trim();
        Set<String> CWDfiles = new TreeSet<>(Utils.plainFilenamesIn(CWD));
        File headCommitHashFile = Utils.join(GITLET_DIR, "ref", "heads", branchName);
        String headCommitHash = Utils.readContentsAsString(headCommitHashFile).trim();
        File headCommitFile = Utils.join(OBJECT_DIR, headCommitHash);
        Commit headCommit = Utils.readObject(headCommitFile, Commit.class);
        Map<String, String> tracking = headCommit.getTracking();
        File stagingAreaFile = getIndex();
        StagingArea stagingArea = Utils.readObject(stagingAreaFile, StagingArea.class);
        Map<String, String> added = stagingArea.getAdded();
        Set<String> removed = stagingArea.getRemoved();
        for (String file : CWDfiles) {
            // 获取文件状态
            boolean isTracked = tracking.containsKey(file);
            boolean isStaged = added.containsKey(file);
            boolean isRemoved = removed.contains(file);
            if (!isStaged && (!isTracked || isRemoved)) {
                if (commit.getTracking().keySet().contains(file)) {
                    System.out.println("There is an untracked file in the way; delete it, or add and commit it first.");
                    System.exit(0);
                }
            }
        }
    }

    /**
     * 核心复用方法：将 CWD 重置为指定 Commit 的状态
     * 包含：Untracked 检查、覆盖文件、删除多余文件、清空暂存区
     */
    private static void checkoutAllFiles(Commit targetCommit) {
        // 1. 安全检查 (Untracked Check)
        hasUntracked(targetCommit);

        // 2. 覆盖/添加文件 (从 Target 搬运到 CWD)
        Map<String, String> targetTracking = targetCommit.getTracking();
        for (Map.Entry<String, String> entry : targetTracking.entrySet()) {
            String fileName = entry.getKey();
            String blobHash = entry.getValue();
            File blobFile = Utils.join(OBJECT_DIR, blobHash);
            Blob blob = Utils.readObject(blobFile, Blob.class);
            Utils.writeContents(Utils.join(Repository.CWD, fileName), new String(blob.getContent(), StandardCharsets.UTF_8));
        }

        // 3. 删除多余文件 (Current 有，但 Target 没有)
        Commit currentCommit = getHeadCommit(); // 获取当前 commit
        Map<String, String> currentTracking = currentCommit.getTracking();
        for (String fileName : currentTracking.keySet()) {
            if (!targetTracking.containsKey(fileName)) {
                Utils.restrictedDelete(Utils.join(Repository.CWD, fileName));
            }
        }

        // 4. 清空暂存区
        File index = Utils.join(GITLET_DIR, "index");
        StagingArea area = Utils.readObject(index, StagingArea.class);
        area.clear();
        Utils.writeObject(index, area);
    }

    private static String getCurrentBranchName() {
        String branchName = Utils.readContentsAsString(Utils.join(GITLET_DIR, "HEAD")).trim();
        return branchName;
    }

    private static String getHeadCommitHash() {
        String branch = getCurrentBranchName();
        File head = Utils.join(GITLET_DIR, "ref", "heads", branch);
        String headCommitHash = Utils.readContentsAsString(head).trim();
        return headCommitHash;
    }

    private static Set<String> markHeadBranch() {
        Set<String> marked = new HashSet<>();
        Commit headCommit = getHeadCommit();
        String headHash = getHeadCommitHash();
        Queue<String> queue = new LinkedList<>();
        if (headHash != null) {
            marked.add(headHash);
            queue.add(headHash);
        }
        while (!queue.isEmpty()) {
            String currentHash = queue.poll();
            Commit currentCommit = getCommitByHash(currentHash);
            String parent1 = currentCommit.getParent();
            if (parent1 != null && !marked.contains(parent1)) {
                queue.add(parent1);
                marked.add(parent1);
            }
            String parent2 = currentCommit.getSecondParent();
            if (parent2 != null && !marked.contains(parent2)) {
                queue.add(parent2);
                marked.add(parent2);
            }
        }
        return marked;
    }

    public static String getSplit(Set<String> set, String targetBranch) {
        File targetBranchCommitHashFile = Utils.join(GITLET_DIR, "ref", "heads", targetBranch);
        String targetBranchCommitHash = Utils.readContentsAsString(targetBranchCommitHashFile).trim();
        Commit targetBranchCommit = Utils.readObject(Utils.join(OBJECT_DIR, targetBranchCommitHash), Commit.class);
        Queue<String> queue = new LinkedList<>();
        queue.add(targetBranchCommitHash);
        while (!queue.isEmpty()) {
            String currentHash = queue.poll();
            Commit currentCommit = getCommitByHash(currentHash);
            if (set.contains(currentHash)) {
                return currentHash;
            }
            String parent1 = currentCommit.getParent();
            if (parent1 != null && !queue.contains(parent1)) {
                queue.add(parent1);
            }
            String parent2 = currentCommit.getSecondParent();
            if (parent2 != null && !queue.contains(parent2)) {
                queue.add(parent2);
            }
        }
        return null;
    }

    private static boolean isSame(String a, String b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.equals(b);
    }

    private static String createConflictString(String headHash, String targetHash) {
//        String headContent;
//        String targetContent;
//        if (headHash != null) {
//            File headBlob = Utils.join(OBJECT_DIR, headHash);
//            headContent = Utils.readContentsAsString(headBlob);
//        } else {
//            headContent = "";
//        }
//        if (targetHash != null) {
//            File targetBlob = Utils.join(OBJECT_DIR, targetHash);
//            targetContent = Utils.readContentsAsString(targetBlob);
//        } else {
//            targetContent = "";
//        }
//        return "<<<<<<< HEAD" + "\n" + headContent + "\n" + "=======" + "\n" + targetContent + "\n" + ">>>>>>>";
        String headContent = "";
        String targetContent = "";

        // 1. 读取并反序列化 HEAD 内容
        if (headHash != null) {
            File headFile = Utils.join(OBJECT_DIR, headHash);
            Blob headBlob = Utils.readObject(headFile, Blob.class);
            // 假设 Blob 里有 getContent() 方法或者是 public 字段
            // 使用 StandardCharsets.UTF_8 防止中文乱码
            headContent = new String(headBlob.getContent(), StandardCharsets.UTF_8);
        }

        // 2. 读取并反序列化 Target 内容
        if (targetHash != null) {
            File targetFile = Utils.join(OBJECT_DIR, targetHash);
            Blob targetBlob = Utils.readObject(targetFile, Blob.class);
            targetContent = new String(targetBlob.getContent(), StandardCharsets.UTF_8);
        }

        // 3. 拼接字符串 (严格遵守 Spec)
        // 逻辑：
        // Start: "<<<<<<< HEAD\n"
        // Middle: headContent (不要自作主张加 \n)
        // Split: "=======\n"
        // End: targetContent (不要自作主张加 \n)
        // Footer: ">>>>>>>\n"

        return "<<<<<<< HEAD\n" + headContent + "=======\n" + targetContent + ">>>>>>>\n";
    }
}
