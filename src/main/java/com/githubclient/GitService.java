package com.githubclient;

import org.eclipse.jgit.api.*;
import org.eclipse.jgit.api.errors.*;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.transport.*;
import org.eclipse.jgit.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class GitService {
    private Git git;
    private Repository repository;
    private String username;
    private String password;
    private String repoPath;
    private String lastErrorMessage;
    
    public boolean openRepository(String path) {
        try {
            File repoDir = new File(path);
            if (!repoDir.exists()) {
                return false;
            }
            
            git = Git.open(repoDir);
            repository = git.getRepository();
            repoPath = path;
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public boolean isRepositoryOpen() {
        return git != null && repository != null;
    }
    
    public void setCredentials(String username, String password) {
        this.username = username;
        this.password = password;
    }
    
    public String getCurrentBranch() {
        if (!isRepositoryOpen()) {
            return null;
        }
        try {
            return repository.getBranch();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
    
    public List<String> getLocalBranches() {
        List<String> branches = new ArrayList<>();
        if (!isRepositoryOpen()) {
            return branches;
        }
        
        try {
            List<Ref> branchRefs = git.branchList().call();
            for (Ref ref : branchRefs) {
                branches.add(Repository.shortenRefName(ref.getName()));
            }
        } catch (GitAPIException e) {
            e.printStackTrace();
        }
        
        return branches;
    }
    
    public List<String> getRemoteBranches() {
        List<String> branches = new ArrayList<>();
        if (!isRepositoryOpen()) {
            return branches;
        }
        
        try {
            List<Ref> branchRefs = git.branchList()
                    .setListMode(ListBranchCommand.ListMode.REMOTE)
                    .call();
            for (Ref ref : branchRefs) {
                branches.add(Repository.shortenRefName(ref.getName()));
            }
        } catch (GitAPIException e) {
            e.printStackTrace();
        }
        
        return branches;
    }
    
    public boolean switchBranch(String branchName) {
        if (!isRepositoryOpen()) {
            return false;
        }
        
        try {
            git.checkout()
                    .setName(branchName)
                    .call();
            return true;
        } catch (GitAPIException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public boolean commit(String message) {
        if (!isRepositoryOpen()) {
            return false;
        }
        
        try {
            Status status = git.status().call();
            if (status.hasUncommittedChanges() || !status.getUntracked().isEmpty()) {
                git.add()
                        .addFilepattern(".")
                        .call();
                
                git.commit()
                        .setMessage(message)
                        .call();
                return true;
            } else {
                return false;
            }
        } catch (GitAPIException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public boolean push() {
        lastErrorMessage = null;
        
        if (!isRepositoryOpen()) {
            lastErrorMessage = "仓库未打开";
            return false;
        }
        
        try {
            String currentBranch = getCurrentBranch();
            if (currentBranch == null) {
                lastErrorMessage = "无法获取当前分支";
                return false;
            }
            
            log("准备推送分支: " + currentBranch);
            log("使用凭证 - 用户名: " + (username != null ? username : "未设置"));
            
            PushCommand pushCommand = git.push()
                    .setCredentialsProvider(getCredentialsProvider())
                    .setRemote("origin")
                    .add(currentBranch);
            
            Iterable<PushResult> results = pushCommand.call();
            
            return analyzePushResults(results, false);
            
        } catch (GitAPIException e) {
            String errorMessage = e.getMessage();
            log("Push 异常: " + errorMessage);
            
            if (errorMessage != null && 
                (errorMessage.contains("does not exist") || 
                 errorMessage.contains("src refspec") ||
                 errorMessage.contains("remote branch") ||
                 errorMessage.contains("not found"))) {
                
                log("检测到远程分支不存在，尝试创建并推送...");
                return pushWithCreateBranch();
            }
            
            lastErrorMessage = "Push 异常: " + errorMessage;
            e.printStackTrace();
            return false;
        }
    }
    
    private boolean pushWithCreateBranch() {
        lastErrorMessage = null;
        
        try {
            String currentBranch = getCurrentBranch();
            if (currentBranch == null) {
                lastErrorMessage = "无法获取当前分支";
                return false;
            }
            
            log("尝试创建并推送远程分支: " + currentBranch);
            
            RefSpec refSpec = new RefSpec(
                    Constants.R_HEADS + currentBranch + ":" + Constants.R_HEADS + currentBranch);
            
            PushCommand pushCommand = git.push()
                    .setCredentialsProvider(getCredentialsProvider())
                    .setRemote("origin")
                    .setRefSpecs(refSpec);
            
            Iterable<PushResult> results = pushCommand.call();
            
            return analyzePushResults(results, true);
            
        } catch (GitAPIException e) {
            lastErrorMessage = "创建远程分支失败: " + e.getMessage();
            log("创建远程分支异常: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    private boolean analyzePushResults(Iterable<PushResult> results, boolean isCreateBranch) {
        StringBuilder errorBuilder = new StringBuilder();
        boolean allSuccess = true;
        
        for (PushResult result : results) {
            log("分析推送结果: " + result.getURI());
            
            for (RemoteRefUpdate update : result.getRemoteUpdates()) {
                RemoteRefUpdate.Status status = update.getStatus();
                String refName = update.getRemoteName();
                
                log("远程引用: " + refName + ", 状态: " + status);
                
                switch (status) {
                    case OK:
                        log("✓ 推送成功: " + refName);
                        break;
                    case UP_TO_DATE:
                        log("✓ 分支已是最新: " + refName);
                        break;
                    case REJECTED_NONFASTFORWARD:
                        errorBuilder.append("推送被拒绝: 远程分支有新的提交，需要先拉取 (").append(refName).append(")\n");
                        allSuccess = false;
                        break;
                    case REJECTED_NODELETE:
                        errorBuilder.append("推送被拒绝: 不允许删除远程分支 (").append(refName).append(")\n");
                        allSuccess = false;
                        break;
                    case REJECTED_OTHER_REASON:
                        errorBuilder.append("推送被拒绝: ").append(update.getMessage()).append(" (").append(refName).append(")\n");
                        allSuccess = false;
                        break;
                    case NOT_ATTEMPTED:
                        errorBuilder.append("未尝试推送: ").append(refName).append("\n");
                        allSuccess = false;
                        break;
                    case AWAITING_REPORT:
                        errorBuilder.append("等待报告: ").append(refName).append("\n");
                        allSuccess = false;
                        break;
                    default:
                        errorBuilder.append("未知状态: ").append(status).append(" (").append(refName).append(")\n");
                        allSuccess = false;
                        break;
                }
            }
            
            String messages = result.getMessages();
            if (messages != null && !messages.isEmpty()) {
                log("远程消息: " + messages);
            }
        }
        
        if (!allSuccess) {
            lastErrorMessage = errorBuilder.toString();
            log("推送失败: " + lastErrorMessage);
        }
        
        return allSuccess;
    }
    
    private CredentialsProvider getCredentialsProvider() {
        if (StringUtils.isEmptyOrNull(username) || StringUtils.isEmptyOrNull(password)) {
            return null;
        }
        return new UsernamePasswordCredentialsProvider(username, password);
    }
    
    public boolean cloneRepository(String url, String localPath, String username, String password) {
        try {
            this.username = username;
            this.password = password;
            
            CloneCommand cloneCommand = Git.cloneRepository()
                    .setURI(url)
                    .setDirectory(new File(localPath));
            
            if (!StringUtils.isEmptyOrNull(username) && !StringUtils.isEmptyOrNull(password)) {
                cloneCommand.setCredentialsProvider(getCredentialsProvider());
            }
            
            git = cloneCommand.call();
            repository = git.getRepository();
            repoPath = localPath;
            
            return true;
            
        } catch (GitAPIException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    public String getRepoPath() {
        return repoPath;
    }
    
    public String getLastErrorMessage() {
        return lastErrorMessage;
    }
    
    public boolean hasCredentials() {
        return !StringUtils.isEmptyOrNull(username) && !StringUtils.isEmptyOrNull(password);
    }
    
    public String getUsername() {
        return username;
    }
    
    private void log(String message) {
        System.out.println("[GitService] " + message);
    }
    
    public void close() {
        if (git != null) {
            git.close();
        }
        if (repository != null) {
            repository.close();
        }
        git = null;
        repository = null;
    }
}
