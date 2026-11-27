package edu.polyu.comp5511.hotelselection.api;

import edu.polyu.comp5511.hotelselection.domain.Requirements;
import edu.polyu.comp5511.hotelselection.service.SessionHistoryService;
import edu.polyu.comp5511.hotelselection.agent.ModelCallCounter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@RestController
@Validated
@RequestMapping("/api/agent/sessions")
public class AgentController {
    private static final Logger log = LoggerFactory.getLogger(AgentController.class);
    private final SessionHistoryService history;
    private final ExecutorService streams = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "observation-stream");
        thread.setDaemon(true);
        return thread;
    });

    public AgentController(SessionHistoryService history) {
        this.history = history;
    }

    @PostMapping
    public AgentReply create(@Valid @RequestBody CreateSessionRequest request) {
        return history.create(request.userId(), rankingLabel(request.ranking()));
    }

    @GetMapping
    public List<SessionSummary> list(@RequestParam @NotBlank String userId) {
        return history.list(userId);
    }

    @GetMapping("/{sessionId}")
    public SessionHistory get(@PathVariable String sessionId, @RequestParam @NotBlank String userId) {
        return history.get(sessionId, userId);
    }

    @DeleteMapping("/{sessionId}")
    public void delete(@PathVariable String sessionId, @RequestParam @NotBlank String userId) {
        history.delete(sessionId, userId);
    }

    @PostMapping("/{sessionId}/messages")
    public AgentReply message(
            @PathVariable String sessionId,
            @Valid @RequestBody AgentMessageRequest request) {
        ModelCallCounter counter = new ModelCallCounter();
        long startNanos = System.nanoTime();
        log.info("请求 {} 开始处理酒店查询。", counter.traceId());
        try {
            AgentReply reply = history.send(sessionId, request.userId(), request.text(), counter, startNanos,
                    (observation, requirements) -> {}, baselineRanking(request));
            log.info("请求 {} 处理完成：状态={}，模型调用={}，耗时={} 毫秒",
                    counter.traceId(), reply.state(), counter.count(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            return reply;
        } catch (RuntimeException exception) {
            log.warn("请求 {} 处理失败：异常类型={}，模型调用={}，耗时={} 毫秒",
                    counter.traceId(), exception.getClass().getSimpleName(), counter.count(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
            try {
                history.recordFailedMessage(sessionId, request.userId(), counter, startNanos);
            } catch (RuntimeException recordingFailure) {
                exception.addSuppressed(recordingFailure);
                log.error("无法记录会话消息失败指标。", recordingFailure);
            }
            throw exception;
        }
    }

    @PostMapping(path = "/{sessionId}/messages/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter messageStream(
            @PathVariable String sessionId,
            @Valid @RequestBody AgentMessageRequest request) {
        SseEmitter emitter = new SseEmitter(TimeUnit.MINUTES.toMillis(10));
        ModelCallCounter counter = new ModelCallCounter();
        long startNanos = System.nanoTime();
        streams.execute(() -> {
            try {
                AgentReply reply = history.send(sessionId, request.userId(), request.text(), counter, startNanos,
                        (observation, requirements) -> send(emitter, "observation",
                                new StreamObservation(observation.toolName(), observation.status(),
                                        observation.summary(), requirements)),
                        baselineRanking(request));
                send(emitter, "reply", reply);
                emitter.complete();
            } catch (RuntimeException exception) {
                log.warn("请求 {} 流式处理失败：异常类型={}，模型调用={}，耗时={} 毫秒",
                        counter.traceId(), exception.getClass().getSimpleName(), counter.count(),
                        TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos));
                try {
                    history.recordFailedMessage(sessionId, request.userId(), counter, startNanos);
                } catch (RuntimeException recordingFailure) {
                    exception.addSuppressed(recordingFailure);
                    log.error("无法记录会话消息失败指标。", recordingFailure);
                }
                try {
                    send(emitter, "error", Map.of("message", errorMessage(exception)));
                    emitter.complete();
                } catch (RuntimeException sendFailure) {
                    emitter.completeWithError(exception);
                }
            }
        });
        return emitter;
    }

    private void send(SseEmitter emitter, String name, Object data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(data));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private boolean baselineRanking(AgentMessageRequest request) {
        return "baseline".equals(rankingLabel(request.ranking()));
    }

    private String rankingLabel(String ranking) {
        if (ranking == null || ranking.isBlank() || "model".equals(ranking)) {
            return "model";
        }
        if ("baseline".equals(ranking)) {
            return "baseline";
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "排序方式无效。");
    }

    private String errorMessage(RuntimeException exception) {
        if (exception instanceof ResponseStatusException status && status.getReason() != null) {
            return status.getReason();
        }
        return "处理失败，请稍后重试。";
    }

    private record StreamObservation(String toolName, String status, String summary, Requirements requirements) {}

    @PostMapping("/{sessionId}/feedback")
    public Map<String, Boolean> feedback(
            @PathVariable String sessionId,
            @Valid @RequestBody FeedbackRequest request) {
        history.feedback(sessionId, request.userId(), request.hotelId(), request.rating(), request.comment());
        return Map.of("saved", true);
    }
}
