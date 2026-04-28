package com.githubclient;

import org.eclipse.jgit.api.*;
import org.eclipse.jgit.api.errors.*;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.transport.*;
import org.eclipse.jgit.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GitService {
    private Git git;
    private Repository repository;
    private String username;
    private String password;
    private String repoPath;
    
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
        if (!isRepositoryOpen()) {
            return false;
        }
        
        try {
            String currentBranch = getCurrentBranch();
            if (currentBranch == null) {
                return false;
            }
            
            PushCommand pushCommand = git.push()
                    .setCredentialsProvider(getCredentialsProvider())
                    .setRemote("origin")
                    .add(currentBranch);
            
            pushCommand.call();
            return true;
            
        } catch (GitAPIException e) {
            String errorMessage = e.getMessage();
            
            if (errorMessage != null && 
                (errorMessage.contains("does not exist") || 
                 errorMessage.contains("src refspec") ||
                 errorMessage.contains("remote branch"))) {
                
                return pushWithCreateBranch();
            }
            
            e.printStackTrace();
            return false;
        }
    }
    
    private boolean pushWithCreateBranch() {
        try {
            String currentBranch = getCurrentBranch();
            if (currentBranch == null) {
                return false;
            }
            
            RefSpec refSpec = new RefSpec(
                    Constants.R_HEADS + currentBranch + ":" + Constants.R_HEADS + currentBranch);
            
            PushCommand pushCommand = git.push()
                    .setCredentialsProvider(getCredentialsProvider())
                    .setRemote("origin")
                    .setRefSpecs(refSpec);
            
            pushCommand.call();
            return true;
            
        } catch (GitAPIException e) {
            e.printStackTrace();
            return false;
        }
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
