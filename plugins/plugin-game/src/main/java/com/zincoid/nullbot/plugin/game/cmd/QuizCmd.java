package com.zincoid.nullbot.plugin.game.cmd;

import com.zincoid.nullbot.plugin.game.GameText;
import com.zincoid.nullbot.core.bot.cmd.Cmd;
import com.zincoid.nullbot.core.bot.cmd.CmdArgs;
import com.zincoid.nullbot.core.bot.cmd.CmdContext;
import com.zincoid.nullbot.core.bot.cmd.CmdMapping;
import com.zincoid.nullbot.core.bot.input.InputMode;
import com.zincoid.nullbot.core.bot.input.InputResult;
import com.zincoid.nullbot.core.bot.plugin.PluginContext;
import com.zincoid.nullbot.spi.event.GroupMsgEvent;
import com.zincoid.nullbot.spi.model.MsgContent;
import com.zincoid.nullbot.core.module.ai.message.AiMsg;
import com.zincoid.nullbot.core.module.ai.model.ModelReq;
import com.zincoid.nullbot.core.module.ai.model.ModelRes;
import com.zincoid.nullbot.core.platform.exception.BotException;
import com.zincoid.nullbot.core.platform.persistence.enums.Effort;
import com.zincoid.nullbot.core.platform.persistence.enums.Language;
import com.zincoid.nullbot.core.platform.util.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 问答指令：生成一道单选题，等待指定用户作答。
 * <p>Quiz command: generates a multiple-choice question and waits for the target user's answer.</p>
 */
@Slf4j
@CmdMapping({"Quiz", "问答"})
@RequiredArgsConstructor
public class QuizCmd implements Cmd {

    private static final int MAX_TOKENS = 2048;
    private static final int MIN_TIMEOUT = 5;
    private static final int MAX_TIMEOUT = 120;

    private static final String PROMPT = """
            Create a multiple-choice question with exactly one correct answer.
            Topic: %s.
            Reply strictly in the following JSON format and nothing else:
            ```
            {
              "answer": "A",
              "timeout": 30,
              "question": "Question text..."
            }
            ```
            Notes:
            1. Set timeout by difficulty: easy 30s, medium 60s, hard 120s.
            2. Do not use LaTeX for formulas.
            3. Write the question and options in %s.""";

    private final PluginContext context;

    private final Set<String> inGame = ConcurrentHashMap.newKeySet();

    // ════ Run ═════════════════════

    @Override
    public void run(CmdContext ctx, GroupMsgEvent event, CmdArgs args) {
        String userId = event.userId();
        if (!inGame.add(userId))
            throw ctx.info(GameText.QUIZ_ALREADY_IN_GAME);
        try {
            String topic = args.rest(ctx.render(GameText.QUIZ_DEFAULT_TOPIC)).trim();
            ctx.send(GameText.QUIZ_GENERATING);
            QuizData data = generate(ctx, topic);
            String question = ctx.render(GameText.QUIZ_QUESTION, data.question(), data.timeout());
            ctx.send(MsgContent.builder().at(userId).text(question).build());
            List<InputResult> inputs = context.inputs().request(
                    InputMode.PS, userId, "[A-Za-z]", data.timeout());
            if (inputs.isEmpty()) {
                ctx.send(GameText.QUIZ_TIMEOUT, event.nickname(), data.answer());
                return;
            }
            if (data.answer().equalsIgnoreCase(inputs.getFirst().message()))
                ctx.send(GameText.QUIZ_CORRECT, event.nickname());
            else ctx.send(GameText.QUIZ_WRONG, event.nickname(), data.answer());
        } finally {
            inGame.remove(userId);
        }
    }

    // ════ Helpers ═════════════════

    private QuizData generate(CmdContext ctx, String topic) {
        String language = ctx.render(GameText.QUIZ_LANGUAGE_NAME);
        ModelRes res;
        try {
            res = context.model().invoke(ModelReq.of(
                    List.of(AiMsg.system(PROMPT.formatted(topic, language))),
                    Effort.HIGH,
                    MAX_TOKENS));
        } catch (RuntimeException e) {
            log.warn("Quiz generation failed: {}", e.getMessage());
            throw ctx.warn(GameText.QUIZ_GENERATE_FAILED);
        }
        String raw = res.content();
        if (raw == null || raw.isBlank())
            throw ctx.warn(GameText.QUIZ_EMPTY_RESPONSE);
        try {
            QuizData data = JsonUtils.parse(extractJson(ctx, raw), QuizData.class);
            String answer = data.answer() == null
                    ? "" : data.answer().trim().toUpperCase(Locale.ROOT);
            String question = data.question() == null ? "" : data.question().trim();
            if (!answer.matches("[A-Z]") || question.isEmpty())
                throw ctx.warn(GameText.QUIZ_MALFORMED_RESPONSE);
            int timeout = Math.clamp(data.timeout(), MIN_TIMEOUT, MAX_TIMEOUT);
            return new QuizData(answer, timeout, question);
        } catch (BotException e) {
            throw ctx.warn(GameText.QUIZ_MALFORMED_RESPONSE);
        }
    }

    private static String extractJson(CmdContext ctx, String raw) {
        int start = raw.indexOf('{');
        if (start < 0) throw ctx.warn(GameText.QUIZ_MALFORMED_RESPONSE);
        return raw.substring(start);
    }

    private record QuizData(String answer, int timeout, String question) {
    }

    // ════ Cmd ═════════════════════

    @Override
    public String getHelp(Language language) {
        return language == Language.EN ? """
                Quiz
                Starts a single-player quiz.
                Usage: Quiz [topic]
                Aliases: 问答
                Access: >=0(normal)""" : """
                Quiz
                开始一轮单人问答。
                用法：Quiz [topic]
                别名：问答
                权限：>=0(normal)""";
    }
}
