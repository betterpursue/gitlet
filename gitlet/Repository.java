package gitlet;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import static gitlet.Utils.join;

// TODO: any imports you need here

/**
 * Represents a gitlet repository.
 *  TODO: It's a good idea to give a description here of what else this Class
 *  does at a high level.
 *  The structure of the repository is as follows:
 *  .gitlet/
 *  - objects:This directory contains the commit objects(SHA-1)
 *  @author TODO
 */
public class Repository {
    /**
     * TODO: add instance variables here.
     *
     * List all instance variables of the Repository class here with a useful
     * comment above them describing what that variable represents and how that
     * variable is used. We've provided two examples for you.
     */

    /**
     * The current working directory.
     */
    public static final File CWD = new File(System.getProperty("user.dir"));
    /**
     * The .gitlet directory.
     */
    public static final File GITLET_DIR = join(CWD, ".gitlet");

    public static final File OBJECT_DIR = join(GITLET_DIR, "object");

    /* TODO: fill in the rest of this class. */
    public static void setupPersistence() {
        if (!GITLET_DIR.exists()) {
            GITLET_DIR.mkdirs();
        }
        if (!OBJECT_DIR.exists()) {
            OBJECT_DIR.mkdirs();
        }
        createIndex();
        createHEAD();
        createBranchPointer();
    }

    public static void writeIndex(String file) {


    }

    public static void clearIndex() {
        File index = Utils.join(GITLET_DIR, "index");
        clearFileByFiles(index);
    }

    private static void createIndex() {
        File index = Utils.join(GITLET_DIR, "index");
        if (!index.exists()) {
            try {
                File parentDir = index.getParentFile();
                if (!parentDir.exists()) {
                    parentDir.mkdirs();
                }
                boolean isCreated = index.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        StagingArea stagingArea = new StagingArea();
        Utils.writeObject(index, stagingArea);
    }

    /**
     * This method is used to create a directory,which is used for containing each branch pointer is pointing at (commit).
     * We use several files to contain the sha-1 hash values of commits thar are pointed by branches.
     */

    public static void createHEAD() {
        File HEAD = Utils.join(GITLET_DIR, "ref/heads");
        if (!HEAD.exists()) {
            HEAD.mkdirs();
        }
    }

    /**
     * This method is used to create a file.This file is to contain the pointer to point at current branch.
     * My opinion is that this file contains the String of current branch's name.
     */
    public static void createBranchPointer() {
        File branch = Utils.join(GITLET_DIR, "HEAD");
        if (branch.exists()) {
            return;
        }
        try {
            File parentDIR = branch.getParentFile();
            if (!parentDIR.exists()) {
                parentDIR.mkdirs();
            }
            boolean isCreated = branch.createNewFile();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * 用NIO的Files类清空文件
     *
     * @param file 要清空的文件对象
     */
    public static void clearFileByFiles(File file) {
        try {
            // 写入空字节数组，直接覆盖文件内容（文件不存在会抛异常）
            Files.write(Paths.get(file.getAbsolutePath()), new byte[0]);
            System.out.println("文件清空成功！");
        } catch (IOException e) {
            // 若文件不存在，可先创建再清空
            if (e.getMessage().contains("不存在")) {
                try {
                    file.createNewFile(); // 创建空文件
                    System.out.println("文件不存在，已创建空文件");
                } catch (IOException ex) {
                    System.err.println("创建文件失败：" + ex.getMessage());
                }
            } else {
                System.err.println("文件清空失败：" + e.getMessage());
            }
        }
    }
}
