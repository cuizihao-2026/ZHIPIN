package com.zhipin.service;

import com.zhipin.config.AiProperties;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class AgentService {

    private final String agentUrl;
    private final RestTemplate restTemplate;

    public AgentService(AiProperties aiProperties) {
        this.agentUrl = aiProperties.getAgent().getUrl();
        this.restTemplate = new RestTemplate();
    }

    /**
     * 调用 Python Agent 服务进行对话
     *
     * @param message          用户消息
     * @param employerId       企业用户ID（可选）
     * @param history          历史对话（可选）
     * @param enableWebSearch  是否启用联网搜索
     * @param enableThinking   是否启用深度思考
     * @return Agent 响应，包含 message、jobs、applications
     */
    public Map<String, Object> chat(String message, Long employerId, List<Map<String, String>> history,
                                    Boolean enableWebSearch, Boolean enableThinking) {
        try {
            String url = agentUrl + "/api/agent/chat";

            Map<String, Object> request = new LinkedHashMap<>();
            request.put("message", message);
            if (employerId != null) {
                request.put("employer_id", employerId);
            }
            if (history != null && !history.isEmpty()) {
                request.put("history", history);
            }
            request.put("enable_web_search", enableWebSearch != null ? enableWebSearch : true);
            request.put("enable_thinking", enableThinking != null ? enableThinking : false);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity,
                    new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {});

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody();
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 调用 Python Agent 服务进行求职者对话
     *
     * @param message          用户消息
     * @param jobseekerId      求职者用户ID（可选）
     * @param history          历史对话（可选）
     * @param enableWebSearch  是否启用联网搜索
     * @param enableThinking   是否启用深度思考
     * @return Agent 响应
     */
    public Map<String, Object> chatAsJobseeker(String message, Long jobseekerId, List<Map<String, String>> history,
                                               Boolean enableWebSearch, Boolean enableThinking) {
        try {
            String url = agentUrl + "/api/agent/chat";

            Map<String, Object> request = new LinkedHashMap<>();
            request.put("message", message);
            if (jobseekerId != null) {
                request.put("jobseeker_id", jobseekerId);
            }
            if (history != null && !history.isEmpty()) {
                request.put("history", history);
            }
            request.put("enable_web_search", enableWebSearch != null ? enableWebSearch : true);
            request.put("enable_thinking", enableThinking != null ? enableThinking : false);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity,
                    new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {});

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody();
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 健康检查
     */
    public boolean isHealthy() {
        try {
            String url = agentUrl + "/api/agent/health";
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url, HttpMethod.GET, null,
                    new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {});
            return response.getStatusCode() == HttpStatus.OK;
        } catch (Exception e) {
            return false;
        }
    }
}
