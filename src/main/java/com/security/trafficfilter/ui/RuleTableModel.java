package com.security.trafficfilter.ui;

import com.security.trafficfilter.FilterRule;
import com.security.trafficfilter.FilterRuleManager;

import javax.swing.table.AbstractTableModel;

public class RuleTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"启用", "名称", "正则表达式", "匹配范围", "动作"};
    private final FilterRuleManager manager;

    public RuleTableModel(FilterRuleManager manager) {
        this.manager = manager;
    }

    @Override
    public int getRowCount() {
        return manager.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        if (columnIndex == 0) return Boolean.class;
        return String.class;
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return columnIndex == 0;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        FilterRule rule = manager.getRule(rowIndex);
        switch (columnIndex) {
            case 0: return rule.isEnabled();
            case 1: return rule.getName();
            case 2: return rule.getPatternStr();
            case 3: return rule.getTarget().name();
            case 4: return rule.getAction().name();
            default: return "";
        }
    }

    @Override
    public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
        if (columnIndex == 0) {
            manager.getRule(rowIndex).setEnabled((Boolean) aValue);
            fireTableCellUpdated(rowIndex, columnIndex);
        }
    }

    public void refresh() {
        fireTableDataChanged();
    }
}
