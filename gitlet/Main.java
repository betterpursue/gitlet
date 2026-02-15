package gitlet;

import java.io.File;

/**
 * Driver class for Gitlet, a subset of the Git version-control system.
 *
 * @author TODO
 */
public class Main {

    /**
     * Usage: java gitlet.Main ARGS, where ARGS contains
     * <COMMAND> <OPERAND1> <OPERAND2> ...
     */
    public static void main(String[] args) {
        // 1. 检查空参数
        if (args.length == 0) {
            System.out.println("Please enter a command.");
            System.exit(0);
        }

        String firstArg = args[0];

        // 2. 【关键】全局检查：除了 init，其他命令都要求 .gitlet 目录存在
        if (!firstArg.equals("init")) {
            File gitletDir = Repository.GITLET_DIR; // 或者使用你的 Repository.GITLET_DIR
            if (!gitletDir.exists()) {
                System.out.println("Not in an initialized Gitlet directory.");
                System.exit(0);
            }
        }
        switch (firstArg) {
            case "init":
                validateNumArgs(args, 1);
                Handle.init();
                break;
            case "add":
                validateNumArgs(args, 2);
                Handle.add(args[1]);
                break;
            case "commit":
                // 特殊检查：Commit 必须有 message，且 message 不能为空
                if (args.length < 2 || args[1].isEmpty()) {
                    System.out.println("Please enter a commit message.");
                    System.exit(0);
                }
                validateNumArgs(args, 2);
                Handle.commit(args[1]);
                break;
            case "rm":
                validateNumArgs(args, 2);
                Handle.rm(args[1]);
                break;
            case "log":
                validateNumArgs(args, 1);
                Handle.log();
                break;
            case "global-log":
                validateNumArgs(args, 1);
                Handle.globalLog();
                break;
            case "find":
                validateNumArgs(args, 2);
                Handle.find(args[1]);
                break;
            case "status":
                validateNumArgs(args, 1);
                Handle.status();
                break;
            case "checkout":
                // checkout 逻辑极其复杂，需要单独处理参数长度
                // 3. 【修复】checkout 的逻辑结构，防止穿透
                if (args.length == 2) {
                    // case: checkout [branch name]
                    Handle.checkoutBranch(args[1]);
                } else if (args.length == 3) {
                    // case: checkout -- [file name]
                    if (!args[1].equals("--")) {
                        System.out.println("Incorrect operands.");
                        System.exit(0);
                    }
                    Handle.checkout(args[2]);
                } else if (args.length == 4) {
                    // case: checkout [commit id] -- [file name]
                    if (!args[2].equals("--")) {
                        System.out.println("Incorrect operands.");
                        System.exit(0);
                    }
                    Handle.checkout(args[1], args[3]);
                } else {
                    System.out.println("Incorrect operands.");
                    System.exit(0);
                }
                break; // 【关键】break 必须在这里！
            case "branch":
                validateNumArgs(args, 2);
                Handle.branch(args[1]);
                break;
            case "rm-branch":
                validateNumArgs(args, 2);
                Handle.rmBranch(args[1]);
                break;
            case "reset":
                validateNumArgs(args, 2);
                Handle.reset(args[1]);
                break;
            case "merge":
                validateNumArgs(args, 2);
                Handle.merge(args[1]);
                break;
            default:
                // 4. 处理未知命令
                System.out.println("No command with that name exists.");
                System.exit(0);
        }
    }

    /**
     * 辅助方法：检查参数数量是否符合预期
     * 如果不符合，打印 "Incorrect operands." 并退出
     */
    public static void validateNumArgs(String[] args, int n) {
        if (args.length != n) {
            System.out.println("Incorrect operands.");
            System.exit(0);
        }
    }
}
