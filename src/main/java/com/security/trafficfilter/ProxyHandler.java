package com.security.trafficfilter;

import burp.api.montoya.proxy.http.InterceptedRequest;
import burp.api.montoya.proxy.http.InterceptedResponse;
import burp.api.montoya.proxy.http.ProxyRequestHandler;
import burp.api.montoya.proxy.http.ProxyRequestReceivedAction;
import burp.api.montoya.proxy.http.ProxyRequestToBeSentAction;
import burp.api.montoya.proxy.http.ProxyResponseHandler;
import burp.api.montoya.proxy.http.ProxyResponseReceivedAction;
import burp.api.montoya.proxy.http.ProxyResponseToBeSentAction;
import burp.api.montoya.core.Annotations;
import burp.api.montoya.core.HighlightColor;
import burp.api.montoya.logging.Logging;

public class ProxyHandler implements ProxyRequestHandler, ProxyResponseHandler {

    private final FilterRuleManager ruleManager;
    private final Logging logging;

    public ProxyHandler(FilterRuleManager ruleManager, Logging logging) {
        this.ruleManager = ruleManager;
        this.logging = logging;
    }

    @Override
    public ProxyRequestReceivedAction handleRequestReceived(InterceptedRequest interceptedRequest) {
        String content = interceptedRequest.toString();
        FilterRuleManager.MatchResult result = ruleManager.checkRequest(content);
        if (result.matched) {
            FilterRule rule = result.rule;
            if (rule.getAction() == FilterRule.Action.DROP) {
                logging.logToOutput("[TrafficFilter] DROP request - rule: " + rule.getName()
                        + " | url: " + interceptedRequest.url());
                return ProxyRequestReceivedAction.drop();
            } else {
                Annotations annotations = interceptedRequest.annotations()
                        .withHighlightColor(HighlightColor.ORANGE)
                        .withNotes("[Filter] matched rule: " + rule.getName());
                return ProxyRequestReceivedAction.continueWith(interceptedRequest, annotations);
            }
        }
        return ProxyRequestReceivedAction.continueWith(interceptedRequest);
    }

    @Override
    public ProxyRequestToBeSentAction handleRequestToBeSent(InterceptedRequest interceptedRequest) {
        return ProxyRequestToBeSentAction.continueWith(interceptedRequest);
    }

    @Override
    public ProxyResponseReceivedAction handleResponseReceived(InterceptedResponse interceptedResponse) {
        String content = interceptedResponse.toString();
        FilterRuleManager.MatchResult result = ruleManager.checkResponse(content);
        if (result.matched) {
            FilterRule rule = result.rule;
            if (rule.getAction() == FilterRule.Action.DROP) {
                logging.logToOutput("[TrafficFilter] DROP response - rule: " + rule.getName()
                        + " | url: " + interceptedResponse.initiatingRequest().url());
                return ProxyResponseReceivedAction.drop();
            } else {
                Annotations annotations = interceptedResponse.annotations()
                        .withHighlightColor(HighlightColor.RED)
                        .withNotes("[Filter] matched rule: " + rule.getName());
                return ProxyResponseReceivedAction.continueWith(interceptedResponse, annotations);
            }
        }
        return ProxyResponseReceivedAction.continueWith(interceptedResponse);
    }

    @Override
    public ProxyResponseToBeSentAction handleResponseToBeSent(InterceptedResponse interceptedResponse) {
        return ProxyResponseToBeSentAction.continueWith(interceptedResponse);
    }
}
