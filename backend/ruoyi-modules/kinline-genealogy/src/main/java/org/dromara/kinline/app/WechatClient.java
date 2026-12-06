package org.dromara.kinline.app;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.kinline.config.KinlineProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * 微信服务端接口：access_token 缓存、文本内容安全检测。
 * 没有配置 AppID / AppSecret（本地开发）时，内容检测直接放行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WechatClient {

    private static final String API = "https://api.weixin.qq.com";

    private final KinlineProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private volatile String accessToken;
    private volatile long tokenExpireAt;

    public boolean configured() {
        KinlineProperties.Wechat wx = properties.getWechat();
        return StrUtil.isNotBlank(wx.getAppId()) && StrUtil.isNotBlank(wx.getAppSecret());
    }

    private synchronized String accessToken() throws Exception {
        if (accessToken != null && System.currentTimeMillis() < tokenExpireAt) {
            return accessToken;
        }
        KinlineProperties.Wechat wx = properties.getWechat();
        String url = API + "/cgi-bin/token?grant_type=client_credential&appid=" + enc(wx.getAppId()) + "&secret=" + enc(wx.getAppSecret());
        JsonNode node = get(url);
        String token = node.path("access_token").asText(null);
        if (token == null) {
            throw new IllegalStateException("获取 access_token 失败：" + node);
        }
        accessToken = token;
        // 提前 5 分钟过期
        tokenExpireAt = System.currentTimeMillis() + (node.path("expires_in").asLong(7200) - 300) * 1000;
        return token;
    }

    /**
     * 文本内容安全检测（msg_sec_check v2）。scene：1 资料、2 评论、3 论坛、4 社交日志。
     * 判定为风险内容时抛出业务异常；接口本身调用失败时放行并记日志，不阻断正常发言。
     */
    public void checkText(String content, String openid, int scene) {
        if (!configured() || StrUtil.isBlank(content) || StrUtil.isBlank(openid) || openid.startsWith("dev_")) {
            return;
        }
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                "content", content, "version", 2, "scene", scene, "openid", openid));
            HttpResponse<String> resp = http.send(HttpRequest.newBuilder(
                    URI.create(API + "/wxa/msg_sec_check?access_token=" + accessToken()))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build(),
                HttpResponse.BodyHandlers.ofString());
            JsonNode node = objectMapper.readTree(resp.body());
            String suggest = node.path("result").path("suggest").asText("pass");
            if ("risky".equals(suggest)) {
                throw new ServiceException("内容未通过安全检测，请修改后再发布");
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.warn("内容安全检测调用失败，暂时放行", e);
        }
    }

    /**
     * 发送订阅消息。data 为「字段名 → 值」，如 thing1 → 李宗盛。返回 true 表示微信已受理。
     */
    public boolean sendSubscribe(String openid, String templateId, String page, Map<String, String> data) {
        if (!configured() || StrUtil.hasBlank(openid, templateId) || openid.startsWith("dev_")) {
            return false;
        }
        try {
            Map<String, Object> wrapped = new java.util.LinkedHashMap<>();
            data.forEach((k, v) -> wrapped.put(k, Map.of("value", v)));
            String body = objectMapper.writeValueAsString(Map.of(
                "touser", openid, "template_id", templateId, "page", page, "data", wrapped,
                "miniprogram_state", "formal", "lang", "zh_CN"));
            HttpResponse<String> resp = http.send(HttpRequest.newBuilder(
                    URI.create(API + "/cgi-bin/message/subscribe/send?access_token=" + accessToken()))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build(),
                HttpResponse.BodyHandlers.ofString());
            JsonNode node = objectMapper.readTree(resp.body());
            int code = node.path("errcode").asInt(0);
            if (code != 0) {
                log.warn("订阅消息发送失败：errcode={} errmsg={}", code, node.path("errmsg").asText());
            }
            return code == 0;
        } catch (Exception e) {
            log.warn("订阅消息发送出错", e);
            return false;
        }
    }

    private JsonNode get(String url) throws Exception {
        HttpResponse<String> resp = http.send(HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(8)).GET().build(), HttpResponse.BodyHandlers.ofString());
        return objectMapper.readTree(resp.body());
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
