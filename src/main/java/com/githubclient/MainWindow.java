package com.githubclient;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.List;

public class MainWindow extends JFrame {
    private GitService gitService;
    
    private JTextField repoPathField;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JTextField commitMessageField;
    private JTextArea logArea;
    private JTree branchTree;
    private DefaultTreeModel treeModel;
    private JLabel currentBranchLabel;
    private JLabel repoStatusLabel;
    
    private JButton loginButton;
    private JButton openRepoButton;
    private JButton refreshButton;
    private JButton switchBranchButton;
    private JButton commitButton;
    private JButton pushButton;
    private JButton cloneButton;
    
    public MainWindow() {
        gitService = new GitService();
        initializeUI();
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                gitService.close();
            }
        });
    }
    
    private void initializeUI() {
        setTitle("GitHub Client");
        setSize(1200, 800);
        setMinimumSize(new Dimension(900, 600));
        
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("文件");
        JMenuItem openItem = new JMenuItem("打开仓库");
        openItem.addActionListener(e -> openRepositoryDialog());
        fileMenu.add(openItem);
        
        JMenuItem cloneItem = new JMenuItem("克隆仓库");
        cloneItem.addActionListener(e -> showCloneDialog());
        fileMenu.add(cloneItem);
        
        JMenuItem exitItem = new JMenuItem("退出");
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);
        setJMenuBar(menuBar);
        
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        JPanel topPanel = createTopPanel();
        mainPanel.add(topPanel, BorderLayout.NORTH);
        
        JPanel centerPanel = createCenterPanel();
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        
        JPanel bottomPanel = createBottomPanel();
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        
        add(mainPanel);
        
        updateUIState();
    }
    
    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "仓库设置", TitledBorder.LEFT, TitledBorder.TOP));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("仓库路径:"), gbc);
        
        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        repoPathField = new JTextField(30);
        repoPathField.setEditable(false);
        panel.add(repoPathField, gbc);
        
        gbc.gridx = 3;
        gbc.gridwidth = 1;
        gbc.weightx = 0.0;
        openRepoButton = new JButton("打开仓库");
        openRepoButton.addActionListener(e -> openRepositoryDialog());
        panel.add(openRepoButton, gbc);
        
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        panel.add(new JLabel("用户名:"), gbc);
        
        gbc.gridx = 1;
        usernameField = new JTextField(20);
        panel.add(usernameField, gbc);
        
        gbc.gridx = 2;
        panel.add(new JLabel("密码/Token:"), gbc);
        
        gbc.gridx = 3;
        passwordField = new JPasswordField(20);
        panel.add(passwordField, gbc);
        
        gbc.gridx = 4;
        loginButton = new JButton("设置凭证");
        loginButton.addActionListener(e -> setCredentials());
        panel.add(loginButton, gbc);
        
        gbc.gridx = 5;
        cloneButton = new JButton("克隆仓库");
        cloneButton.addActionListener(e -> showCloneDialog());
        panel.add(cloneButton, gbc);
        
        return panel;
    }
    
    private JPanel createCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        
        JPanel branchPanel = createBranchPanel();
        panel.add(branchPanel, BorderLayout.CENTER);
        
        JPanel infoPanel = createInfoPanel();
        panel.add(infoPanel, BorderLayout.EAST);
        
        return panel;
    }
    
    private JPanel createBranchPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "分支管理", TitledBorder.LEFT, TitledBorder.TOP));
        
        DefaultMutableTreeNode root = new DefaultMutableTreeNode("分支");
        treeModel = new DefaultTreeModel(root);
        branchTree = new JTree(treeModel);
        branchTree.setCellRenderer(new BranchTreeCellRenderer());
        branchTree.setShowsRootHandles(true);
        branchTree.setRowHeight(28);
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        
        refreshButton = new JButton("刷新");
        refreshButton.setToolTipText("刷新分支列表");
        refreshButton.addActionListener(e -> refreshBranches());
        buttonPanel.add(refreshButton);
        
        switchBranchButton = new JButton("切换分支");
        switchBranchButton.addActionListener(e -> switchBranch());
        buttonPanel.add(switchBranchButton);
        
        panel.add(new JScrollPane(branchTree), BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private JPanel createInfoPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "仓库信息", TitledBorder.LEFT, TitledBorder.TOP));
        panel.setPreferredSize(new Dimension(280, 0));
        
        JPanel statusPanel = new JPanel(new GridLayout(0, 1, 5, 10));
        statusPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        JPanel repoStatusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        repoStatusPanel.add(new JLabel("仓库状态:"));
        repoStatusLabel = new JLabel("未打开仓库");
        repoStatusLabel.setFont(new Font("Dialog", Font.BOLD, 12));
        repoStatusPanel.add(repoStatusLabel);
        statusPanel.add(repoStatusPanel);
        
        JPanel currentBranchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        currentBranchPanel.add(new JLabel("当前分支:"));
        currentBranchLabel = new JLabel("无");
        currentBranchLabel.setFont(new Font("Dialog", Font.BOLD, 14));
        currentBranchLabel.setForeground(new Color(0, 100, 0));
        currentBranchPanel.add(currentBranchLabel);
        statusPanel.add(currentBranchPanel);
        
        panel.add(statusPanel);
        
        JPanel commitPanel = new JPanel(new BorderLayout(5, 5));
        commitPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "提交", TitledBorder.LEFT, TitledBorder.TOP));
        
        JPanel messagePanel = new JPanel(new BorderLayout(5, 5));
        messagePanel.setBorder(new EmptyBorder(5, 5, 5, 5));
        messagePanel.add(new JLabel("提交信息:"), BorderLayout.NORTH);
        
        commitMessageField = new JTextField();
        commitMessageField.setText("Initial commit");
        messagePanel.add(commitMessageField, BorderLayout.CENTER);
        
        commitPanel.add(messagePanel, BorderLayout.CENTER);
        
        JPanel commitButtonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        
        commitButton = new JButton("Commit");
        commitButton.setFont(new Font("Dialog", Font.BOLD, 12));
        commitButton.addActionListener(e -> commit());
        commitButtonPanel.add(commitButton);
        
        pushButton = new JButton("Push");
        pushButton.setFont(new Font("Dialog", Font.BOLD, 12));
        pushButton.addActionListener(e -> push());
        commitButtonPanel.add(pushButton);
        
        commitPanel.add(commitButtonPanel, BorderLayout.SOUTH);
        
        panel.add(commitPanel);
        
        return panel;
    }
    
    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "日志", TitledBorder.LEFT, TitledBorder.TOP));
        
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        scrollPane.setPreferredSize(new Dimension(0, 150));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private void openRepositoryDialog() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fileChooser.setDialogTitle("选择Git仓库目录");
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            openRepository(selectedFile.getAbsolutePath());
        }
    }
    
    private void openRepository(String path) {
        log("正在打开仓库: " + path);
        
        if (gitService.openRepository(path)) {
            repoPathField.setText(path);
            log("仓库打开成功!");
            refreshBranches();
            updateCurrentBranch();
            updateUIState();
        } else {
            log("错误: 无法打开仓库，请确保这是一个有效的Git仓库。");
            JOptionPane.showMessageDialog(this, 
                "无法打开仓库，请确保这是一个有效的Git仓库。", 
                "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void showCloneDialog() {
        JDialog cloneDialog = new JDialog(this, "克隆仓库", true);
        cloneDialog.setLayout(new GridBagLayout());
        cloneDialog.setSize(500, 250);
        cloneDialog.setLocationRelativeTo(this);
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        gbc.gridx = 0;
        gbc.gridy = 0;
        cloneDialog.add(new JLabel("仓库URL:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JTextField urlField = new JTextField(30);
        cloneDialog.add(urlField, gbc);
        
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.0;
        cloneDialog.add(new JLabel("本地路径:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JPanel pathPanel = new JPanel(new BorderLayout(5, 0));
        JTextField localPathField = new JTextField(25);
        pathPanel.add(localPathField, BorderLayout.CENTER);
        JButton browseButton = new JButton("浏览");
        browseButton.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (fileChooser.showSaveDialog(cloneDialog) == JFileChooser.APPROVE_OPTION) {
                localPathField.setText(fileChooser.getSelectedFile().getAbsolutePath());
            }
        });
        pathPanel.add(browseButton, BorderLayout.EAST);
        cloneDialog.add(pathPanel, gbc);
        
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        JButton okButton = new JButton("克隆");
        okButton.setFont(new Font("Dialog", Font.BOLD, 12));
        JButton cancelButton = new JButton("取消");
        
        okButton.addActionListener(e -> {
            String url = urlField.getText().trim();
            String localPath = localPathField.getText().trim();
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword());
            
            if (url.isEmpty() || localPath.isEmpty()) {
                JOptionPane.showMessageDialog(cloneDialog, 
                    "请填写仓库URL和本地路径", 
                    "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            log("正在克隆仓库: " + url);
            
            boolean success = gitService.cloneRepository(url, localPath, username, password);
            
            if (success) {
                log("仓库克隆成功!");
                repoPathField.setText(localPath);
                refreshBranches();
                updateCurrentBranch();
                updateUIState();
                cloneDialog.dispose();
            } else {
                log("错误: 克隆仓库失败。");
                JOptionPane.showMessageDialog(cloneDialog, 
                    "克隆仓库失败，请检查URL和凭证。", 
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        cancelButton.addActionListener(e -> cloneDialog.dispose());
        
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);
        cloneDialog.add(buttonPanel, gbc);
        
        cloneDialog.setVisible(true);
    }
    
    private void setCredentials() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        
        if (username.isEmpty() || password.isEmpty()) {
            log("警告: 用户名或密码为空，某些操作可能需要认证。");
            JOptionPane.showMessageDialog(this, 
                "用户名或密码为空，某些操作可能需要认证。\n\n注意: GitHub不再支持密码认证，请使用Personal Access Token (PAT)。", 
                "提示", JOptionPane.WARNING_MESSAGE);
        } else {
            int option = JOptionPane.showConfirmDialog(this, 
                "重要提示:\n\n" +
                "1. GitHub不再支持账户密码进行Git操作\n" +
                "2. 密码/Token字段应该填入GitHub Personal Access Token (PAT)\n" +
                "3. Token需要 'repo' 权限才能推送代码\n\n" +
                "用户名: " + username + "\n" +
                "确认使用这些凭证？", 
                "确认凭证", 
                JOptionPane.YES_NO_OPTION, 
                JOptionPane.INFORMATION_MESSAGE);
            
            if (option != JOptionPane.YES_OPTION) {
                return;
            }
        }
        
        gitService.setCredentials(username, password);
        log("凭证已设置。用户名: " + (username.isEmpty() ? "未设置" : username));
        if (!password.isEmpty()) {
            log("密码/Token长度: " + password.length() + " 字符");
        }
    }
    
    private void refreshBranches() {
        if (!gitService.isRepositoryOpen()) {
            log("错误: 请先打开一个仓库。");
            return;
        }
        
        log("正在刷新分支列表...");
        
        List<String> localBranches = gitService.getLocalBranches();
        List<String> remoteBranches = gitService.getRemoteBranches();
        String currentBranch = gitService.getCurrentBranch();
        
        DefaultMutableTreeNode root = (DefaultMutableTreeNode) treeModel.getRoot();
        root.removeAllChildren();
        
        DefaultMutableTreeNode localNode = new DefaultMutableTreeNode("本地分支 (" + localBranches.size() + ")");
        for (String branch : localBranches) {
            BranchInfo info = new BranchInfo(branch, true, branch.equals(currentBranch));
            localNode.add(new DefaultMutableTreeNode(info));
        }
        root.add(localNode);
        
        DefaultMutableTreeNode remoteNode = new DefaultMutableTreeNode("远程分支 (" + remoteBranches.size() + ")");
        for (String branch : remoteBranches) {
            BranchInfo info = new BranchInfo(branch, false, false);
            remoteNode.add(new DefaultMutableTreeNode(info));
        }
        root.add(remoteNode);
        
        treeModel.reload();
        
        for (int i = 0; i < branchTree.getRowCount(); i++) {
            branchTree.expandRow(i);
        }
        
        log("分支列表已刷新。本地分支: " + localBranches.size() + ", 远程分支: " + remoteBranches.size());
    }
    
    private void updateCurrentBranch() {
        if (gitService.isRepositoryOpen()) {
            String branch = gitService.getCurrentBranch();
            if (branch != null) {
                currentBranchLabel.setText(branch);
                repoStatusLabel.setText("已连接");
                repoStatusLabel.setForeground(new Color(0, 150, 0));
            } else {
                currentBranchLabel.setText("未知");
                repoStatusLabel.setText("已打开");
            }
        } else {
            currentBranchLabel.setText("无");
            repoStatusLabel.setText("未打开仓库");
            repoStatusLabel.setForeground(Color.RED);
        }
    }
    
    private void switchBranch() {
        if (!gitService.isRepositoryOpen()) {
            log("错误: 请先打开一个仓库。");
            JOptionPane.showMessageDialog(this, 
                "请先打开一个仓库。", 
                "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        TreePath selectedPath = branchTree.getSelectionPath();
        if (selectedPath == null || selectedPath.getPathCount() < 3) {
            log("错误: 请选择一个分支。");
            JOptionPane.showMessageDialog(this, 
                "请选择要切换的分支。", 
                "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        DefaultMutableTreeNode selectedNode = (DefaultMutableTreeNode) selectedPath.getLastPathComponent();
        Object userObject = selectedNode.getUserObject();
        
        if (!(userObject instanceof BranchInfo)) {
            log("错误: 请选择一个有效的分支节点。");
            return;
        }
        
        BranchInfo branchInfo = (BranchInfo) userObject;
        
        if (!branchInfo.isLocal()) {
            log("错误: 只能切换到本地分支。");
            JOptionPane.showMessageDialog(this, 
                "只能切换到本地分支。", 
                "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        if (branchInfo.isCurrent()) {
            log("已经在分支: " + branchInfo.getName());
            return;
        }
        
        log("正在切换到分支: " + branchInfo.getName());
        
        boolean success = gitService.switchBranch(branchInfo.getName());
        
        if (success) {
            log("成功切换到分支: " + branchInfo.getName());
            refreshBranches();
            updateCurrentBranch();
        } else {
            log("错误: 切换分支失败。");
            JOptionPane.showMessageDialog(this, 
                "切换分支失败，请检查控制台输出。", 
                "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void commit() {
        if (!gitService.isRepositoryOpen()) {
            log("错误: 请先打开一个仓库。");
            JOptionPane.showMessageDialog(this, 
                "请先打开一个仓库。", 
                "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String message = commitMessageField.getText().trim();
        if (message.isEmpty()) {
            log("错误: 提交信息不能为空。");
            JOptionPane.showMessageDialog(this, 
                "提交信息不能为空。", 
                "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        log("正在执行 commit: " + message);
        
        boolean success = gitService.commit(message);
        
        if (success) {
            log("Commit 成功!");
            JOptionPane.showMessageDialog(this, 
                "Commit 成功!", 
                "成功", JOptionPane.INFORMATION_MESSAGE);
        } else {
            log("没有可提交的更改或 commit 失败。");
            JOptionPane.showMessageDialog(this, 
                "没有可提交的更改或 commit 失败。", 
                "提示", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void push() {
        if (!gitService.isRepositoryOpen()) {
            log("错误: 请先打开一个仓库。");
            JOptionPane.showMessageDialog(this, 
                "请先打开一个仓库。", 
                "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        if (!gitService.hasCredentials()) {
            log("警告: 未设置凭证，推送可能需要认证。");
            int option = JOptionPane.showConfirmDialog(this, 
                "尚未设置用户名和密码/Token，是否继续？\n公开仓库可能不需要认证，但私有仓库需要。", 
                "确认", 
                JOptionPane.YES_NO_OPTION, 
                JOptionPane.WARNING_MESSAGE);
            if (option != JOptionPane.YES_OPTION) {
                return;
            }
        }
        
        String currentBranch = gitService.getCurrentBranch();
        log("正在 Push 分支: " + currentBranch);
        log("当前用户: " + (gitService.getUsername() != null ? gitService.getUsername() : "未设置"));
        
        boolean success = gitService.push();
        
        if (success) {
            log("✓ Push 成功! (分支: " + currentBranch + ")");
            JOptionPane.showMessageDialog(this, 
                "Push 成功!\n分支: " + currentBranch, 
                "成功", JOptionPane.INFORMATION_MESSAGE);
            refreshBranches();
        } else {
            String errorMsg = gitService.getLastErrorMessage();
            if (errorMsg == null || errorMsg.isEmpty()) {
                errorMsg = "未知错误，请检查控制台输出。";
            }
            
            log("✗ Push 失败: " + errorMsg);
            
            StringBuilder fullErrorMsg = new StringBuilder();
            fullErrorMsg.append("Push 失败!\n\n");
            fullErrorMsg.append("错误详情:\n");
            fullErrorMsg.append(errorMsg);
            fullErrorMsg.append("\n\n");
            fullErrorMsg.append("可能的原因:\n");
            fullErrorMsg.append("1. 凭证错误（用户名/Token不正确）\n");
            fullErrorMsg.append("2. 网络连接问题\n");
            fullErrorMsg.append("3. 远程分支有新提交，需要先pull\n");
            fullErrorMsg.append("4. 没有推送权限\n");
            
            JOptionPane.showMessageDialog(this, 
                fullErrorMsg.toString(), 
                "Push 失败", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void updateUIState() {
        boolean isOpen = gitService.isRepositoryOpen();
        
        refreshButton.setEnabled(isOpen);
        switchBranchButton.setEnabled(isOpen);
        commitButton.setEnabled(isOpen);
        pushButton.setEnabled(isOpen);
    }
    
    private void log(String message) {
        String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
        logArea.append("[" + timestamp + "] " + message + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }
    
    private static class BranchInfo {
        private String name;
        private boolean local;
        private boolean current;
        
        public BranchInfo(String name, boolean local, boolean current) {
            this.name = name;
            this.local = local;
            this.current = current;
        }
        
        public String getName() {
            return name;
        }
        
        public boolean isLocal() {
            return local;
        }
        
        public boolean isCurrent() {
            return current;
        }
        
        @Override
        public String toString() {
            return name + (current ? " [当前]" : "");
        }
    }
    
    private static class BranchTreeCellRenderer extends DefaultTreeCellRenderer {
        private Icon localIcon;
        private Icon remoteIcon;
        private Icon currentIcon;
        
        public BranchTreeCellRenderer() {
            localIcon = UIManager.getIcon("FileView.directoryIcon");
            remoteIcon = UIManager.getIcon("FileView.hardDriveIcon");
            currentIcon = UIManager.getIcon("OptionPane.informationIcon");
        }
        
        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value,
                boolean selected, boolean expanded, boolean leaf, int row, boolean hasFocus) {
            
            super.getTreeCellRendererComponent(tree, value, selected, expanded, leaf, row, hasFocus);
            
            if (value instanceof DefaultMutableTreeNode) {
                DefaultMutableTreeNode node = (DefaultMutableTreeNode) value;
                Object userObject = node.getUserObject();
                
                if (userObject instanceof BranchInfo) {
                    BranchInfo info = (BranchInfo) userObject;
                    
                    if (info.isCurrent()) {
                        setForeground(new Color(0, 100, 0));
                        setFont(getFont().deriveFont(Font.BOLD));
                    } else if (!info.isLocal()) {
                            setForeground(Color.GRAY);
                        }
                    
                    if (info.isCurrent()) {
                        setIcon(currentIcon);
                    } else if (info.isLocal()) {
                        setIcon(localIcon);
                    } else {
                        setIcon(remoteIcon);
                    }
                }
            }
            
            return this;
        }
    }
}
