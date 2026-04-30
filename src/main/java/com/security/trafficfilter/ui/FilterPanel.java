package com.security.trafficfilter.ui;

import com.security.trafficfilter.FilterRule;
import com.security.trafficfilter.FilterRuleManager;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class FilterPanel extends JPanel {

    private final FilterRuleManager ruleManager;
    private final RuleTableModel tableModel;
    private JTable ruleTable;
    private JCheckBox globalEnableCheckbox;
    private JLabel statsLabel;

    public FilterPanel(FilterRuleManager ruleManager) {
        this.ruleManager = ruleManager;
        this.tableModel = new RuleTableModel(ruleManager);
        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildTopPanel(), BorderLayout.NORTH);
        add(buildTablePanel(), BorderLayout.CENTER);
        add(buildButtonPanel(), BorderLayout.SOUTH);
    }

    private JPanel buildTopPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        panel.setBorder(BorderFactory.createTitledBorder("全局设置"));

        globalEnableCheckbox = new JCheckBox("启用流量过滤", true);
        globalEnableCheckbox.setFont(globalEnableCheckbox.getFont().deriveFont(Font.BOLD));
        globalEnableCheckbox.addActionListener(e -> {
            ruleManager.setGlobalEnabled(globalEnableCheckbox.isSelected());
        });

        statsLabel = new JLabel("规则数: 0");
        statsLabel.setForeground(Color.GRAY);

        JLabel noteLabel = new JLabel("  提示: DROP 动作将阻止流量进入 HTTP History; HIGHLIGHT 将标注流量");
        noteLabel.setForeground(new Color(100, 100, 180));
        noteLabel.setFont(noteLabel.getFont().deriveFont(Font.ITALIC, 11f));

        panel.add(globalEnableCheckbox);
        panel.add(new JSeparator(SwingConstants.VERTICAL));
        panel.add(statsLabel);
        panel.add(noteLabel);
        return panel;
    }

    private JScrollPane buildTablePanel() {
        ruleTable = new JTable(tableModel);
        ruleTable.setRowHeight(24);
        ruleTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ruleTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        ruleTable.getColumnModel().getColumn(0).setMaxWidth(60);
        ruleTable.getColumnModel().getColumn(1).setPreferredWidth(120);
        ruleTable.getColumnModel().getColumn(2).setPreferredWidth(300);
        ruleTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        ruleTable.getColumnModel().getColumn(4).setPreferredWidth(80);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        ruleTable.getColumnModel().getColumn(3).setCellRenderer(centerRenderer);
        ruleTable.getColumnModel().getColumn(4).setCellRenderer(centerRenderer);

        JScrollPane scrollPane = new JScrollPane(ruleTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("过滤规则列表"));
        scrollPane.setPreferredSize(new Dimension(700, 300));
        return scrollPane;
    }

    private JPanel buildButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        panel.setBorder(BorderFactory.createTitledBorder("操作"));

        JButton addBtn = new JButton("添加规则");
        JButton editBtn = new JButton("编辑规则");
        JButton deleteBtn = new JButton("删除规则");
        JButton testBtn = new JButton("测试正则");
        JButton clearBtn = new JButton("清空全部");

        addBtn.addActionListener(e -> showAddEditDialog(null, -1));
        editBtn.addActionListener(e -> {
            int row = ruleTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "请先选择一条规则", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            showAddEditDialog(ruleManager.getRule(row), row);
        });
        deleteBtn.addActionListener(e -> {
            int row = ruleTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "请先选择一条规则", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this, "确认删除该规则？", "删除确认", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                ruleManager.removeRule(row);
                tableModel.refresh();
                updateStats();
            }
        });
        testBtn.addActionListener(e -> showTestDialog());
        clearBtn.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this, "确认清空所有规则？", "清空确认", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                while (ruleManager.size() > 0) ruleManager.removeRule(0);
                tableModel.refresh();
                updateStats();
            }
        });

        panel.add(addBtn);
        panel.add(editBtn);
        panel.add(deleteBtn);
        panel.add(new JSeparator(SwingConstants.VERTICAL));
        panel.add(testBtn);
        panel.add(clearBtn);
        return panel;
    }

    private void showAddEditDialog(FilterRule existingRule, int editIndex) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                existingRule == null ? "添加规则" : "编辑规则", true);
        dialog.setLayout(new BorderLayout(8, 8));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        JTextField nameField = new JTextField(existingRule != null ? existingRule.getName() : "", 20);
        JTextField patternField = new JTextField(existingRule != null ? existingRule.getPatternStr() : "", 30);
        JComboBox<FilterRule.Target> targetBox = new JComboBox<>(FilterRule.Target.values());
        JComboBox<FilterRule.Action> actionBox = new JComboBox<>(FilterRule.Action.values());
        JCheckBox enabledCheck = new JCheckBox("启用", existingRule == null || existingRule.isEnabled());

        if (existingRule != null) {
            targetBox.setSelectedItem(existingRule.getTarget());
            actionBox.setSelectedItem(existingRule.getAction());
        }

        JLabel patternStatus = new JLabel("  ");

        patternField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { validatePattern(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { validatePattern(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { validatePattern(); }
            void validatePattern() {
                try {
                    Pattern.compile(patternField.getText());
                    patternStatus.setText("✓ 正则有效");
                    patternStatus.setForeground(new Color(0, 150, 0));
                } catch (PatternSyntaxException ex) {
                    patternStatus.setText("✗ " + ex.getDescription());
                    patternStatus.setForeground(Color.RED);
                }
            }
        });

        gbc.gridx = 0; gbc.gridy = 0; form.add(new JLabel("规则名称:"), gbc);
        gbc.gridx = 1; form.add(nameField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; form.add(new JLabel("正则表达式:"), gbc);
        gbc.gridx = 1; form.add(patternField, gbc);
        gbc.gridx = 1; gbc.gridy = 2; form.add(patternStatus, gbc);
        gbc.gridx = 0; gbc.gridy = 3; form.add(new JLabel("匹配范围:"), gbc);
        gbc.gridx = 1; form.add(targetBox, gbc);
        gbc.gridx = 0; gbc.gridy = 4; form.add(new JLabel("执行动作:"), gbc);
        gbc.gridx = 1; form.add(actionBox, gbc);
        gbc.gridx = 0; gbc.gridy = 5; gbc.gridwidth = 2; form.add(enabledCheck, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okBtn = new JButton("确定");
        JButton cancelBtn = new JButton("取消");
        btnPanel.add(okBtn);
        btnPanel.add(cancelBtn);

        okBtn.addActionListener(e -> {
            String name = nameField.getText().trim();
            String pattern = patternField.getText().trim();
            if (name.isEmpty() || pattern.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "名称和正则表达式不能为空", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                Pattern.compile(pattern);
            } catch (PatternSyntaxException ex) {
                JOptionPane.showMessageDialog(dialog, "正则表达式语法错误: " + ex.getDescription(), "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }
            FilterRule rule = new FilterRule(name, pattern, enabledCheck.isSelected(),
                    (FilterRule.Target) targetBox.getSelectedItem(),
                    (FilterRule.Action) actionBox.getSelectedItem());
            if (editIndex >= 0) {
                ruleManager.removeRule(editIndex);
                ruleManager.addRule(rule);
            } else {
                ruleManager.addRule(rule);
            }
            tableModel.refresh();
            updateStats();
            dialog.dispose();
        });
        cancelBtn.addActionListener(e -> dialog.dispose());

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(btnPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showTestDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "测试正则", true);
        dialog.setLayout(new BorderLayout(8, 8));

        JPanel inputPanel = new JPanel(new GridBagLayout());
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField regexField = new JTextField(30);
        JTextArea testText = new JTextArea(8, 40);
        testText.setLineWrap(true);
        JLabel resultLabel = new JLabel("输入正则和测试文本，点击测试");
        resultLabel.setFont(resultLabel.getFont().deriveFont(Font.BOLD));

        gbc.gridx = 0; gbc.gridy = 0; inputPanel.add(new JLabel("正则表达式:"), gbc);
        gbc.gridx = 1; inputPanel.add(regexField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
        inputPanel.add(new JLabel("测试文本:"), gbc);
        gbc.gridy = 2;
        inputPanel.add(new JScrollPane(testText), gbc);
        gbc.gridy = 3;
        inputPanel.add(resultLabel, gbc);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton testBtn = new JButton("测试");
        JButton closeBtn = new JButton("关闭");

        testBtn.addActionListener(e -> {
            String regex = regexField.getText().trim();
            String text = testText.getText();
            if (regex.isEmpty()) {
                resultLabel.setText("请输入正则表达式");
                resultLabel.setForeground(Color.ORANGE);
                return;
            }
            try {
                Pattern p = Pattern.compile(regex, Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
                boolean match = p.matcher(text).find();
                if (match) {
                    resultLabel.setText("✓ 匹配成功！该流量将被规则命中");
                    resultLabel.setForeground(new Color(0, 150, 0));
                } else {
                    resultLabel.setText("✗ 未匹配，该流量不会被过滤");
                    resultLabel.setForeground(Color.RED);
                }
            } catch (PatternSyntaxException ex) {
                resultLabel.setText("正则错误: " + ex.getDescription());
                resultLabel.setForeground(Color.RED);
            }
        });
        closeBtn.addActionListener(e -> dialog.dispose());

        btnPanel.add(testBtn);
        btnPanel.add(closeBtn);

        dialog.add(inputPanel, BorderLayout.CENTER);
        dialog.add(btnPanel, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void updateStats() {
        statsLabel.setText("规则数: " + ruleManager.size());
    }
}
