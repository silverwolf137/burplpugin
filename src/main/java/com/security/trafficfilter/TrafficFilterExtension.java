package com.security.trafficfilter;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import com.security.trafficfilter.ui.FilterPanel;

import javax.swing.*;

public class TrafficFilterExtension implements BurpExtension {

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName("Traffic Filter");

        FilterRuleManager ruleManager = new FilterRuleManager();
        ProxyHandler proxyHandler = new ProxyHandler(ruleManager, api.logging());

        api.proxy().registerRequestHandler(proxyHandler);
        api.proxy().registerResponseHandler(proxyHandler);

        FilterPanel filterPanel = new FilterPanel(ruleManager);
        api.userInterface().registerSuiteTab("Traffic Filter", filterPanel);

        api.logging().logToOutput("Traffic Filter plugin loaded successfully.");
    }
}
