package io.github.eduardosantiag0.kaizan_companion.utils;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.AnalysisJobEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.UserInfoEntity;
import io.github.eduardosantiag0.kaizan_companion.features.sources.ogs.dtos.MinimalPlayer;
import io.github.eduardosantiag0.sgf.model.SgfCollection;
import io.github.eduardosantiag0.sgf.model.SgfGameTree;
import io.github.eduardosantiag0.sgf.model.SgfNode;
import io.github.eduardosantiag0.sgf.parser.SgfParser;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class MessageFormatter {

    public static String requestCompleted(String fileName) {
        return formatCompleted("📄 Game: " + fileName);
    }

    public static String requestCompleted(byte[] file) {

        SgfCollection collection = new SgfParser().parse(file);
        SgfGameTree game = collection.game(0);
        SgfNode root = game.root();

        String black = root.value("PB").orElse("Unknown");
        String white = root.value("PW").orElse("Unknown");

        String match = """
            \n
            ⚔ THE MATCH

            ● %s
                 VS
            ○ %s
            """.formatted(black, white);

        return formatCompleted(match);
    }

    public static String formatStart(String firstName) {
        return """
            \n
           ⛩️ KAIZEN COMPANION
            ━━━━━━━━━━━━━━━━━━━━━

            Welcome, %s! 👋

            Every game is an opportunity to improve.

            Kaizen uses KataGo to analyze your Go
            (Baduk) games, highlighting the most
            important moments of each phase:

            ◉ Opening
            ◉ Middlegame
            ◉ Endgame

            ━━━━━━━━━━━━━━━━━━━━━

            🎯 START STUDYING

            Analyze your first game:

            /study <game_url>

            Or analyze multiple games:

            /collection <url1> <url2> ...

            🔗 CONNECT YOUR ACCOUNT

            Link your OGS or Dragon Go Server
            account to unlock /random and /last_game.

            /add_account_ogs <username>
            /add_account_dragon <profile_url>

            📋 MANAGE YOUR ANALYSES

            /queue — View pending analyses
            /resign — Cancel an analysis
            /my_profile — View linked accounts

            📬 INTEGRATIONS

            /add_email — Receive reviews by email
            /add_google_drive — Save to Google Drive
            /unlink — Remove a connection

            ━━━━━━━━━━━━━━━━━━━━━

            ● Learn from your games.
            ○ Improve one move at a time.

            ⛩️ Your next move starts here.
            """.formatted(firstName);
    }

    public static String formatMyProfile(UserInfoEntity userInfo) {
        return """
            \n
            ╭─── ⛩ KAIZEN ⛩ ───╮

              ◉ MY PROFILE

            %s
            ╰───────────────────╯
            """.formatted(userInfo.toString());
    }

    private static String formatCompleted(String details) {
        return """
            \n
            ╭ ⛩ KAIZEN COMPANION ⛩ ╮

                   ● ─┬─ ○
                   │  │  │
                   ├─ ◉ ─┤
                   │  │  │
                   ○ ─┴─ ●

              ◉ ANALYSIS COMPLETE!

            ╰──────────────────╯

            %s

            ● ━━━━━━━ ◉ ━━━━━━━ ○
            """.formatted(details);
    }


    public static String requestReceived() {
        return """
            \n
            ⏳ REQUEST RECEIVED

            Fetching your game and preparing the analysis...

            ● ─── ◌ ─── ○
            """;
    }


    public static String requestsIsInQueue(String correlationId) {
        return """
            \n
            ⏳ ANALYSIS QUEUED

            Your game is waiting to be analyzed.

            ◉ Job ID: %s

            📊 Track your progress with /queue

            ● ─── ◌ ─── ○
            """.formatted(correlationId);
    }


    public static String requestFailed() {
        return """
            \n
            ┌─ ✕ REQUEST FAILED ✕  ─┐

              We were not able to process
              your request.

              ↻ Try again?

            └────────────────────┘
            """;

    }


    public static String unknownMessage() {
        return """
            \n
            ┌─ ✕ I DIDN'T UNDERSTAND ✕ ──┐

              Send a game link (OGS or Dragon),
              or
              use /start to see what I can do.

            └──────────────────────────┘
            """;
    }

    public static String systemOffline() {
        return """
        \n
        ┌─ ✕ SYSTEM OFFLINE ✕ ──┐

          Our service is temporarily unavailable.

          ↻ Please try again later.

        └───────────────────────┘
        """;
    }


    public static String formatAccountLinked(String identifier, String platform) {
        return """
            \n
            ╭─── ⛩ KAIZEN ⛩ ───╮

              ✓ ACCOUNT LINKED!

              ◉ Player: %s
              ◉ Platform: %s

            ╰───────────────────╯
            """.formatted(identifier, platform);
    }

    public static String formatUnlinked(String target) {
        return """
            \n
            ⛩ KAIZEN COMPANION
            ━━━━━━━━━━━━━━━━━━━

            ✓ UNLINKED!

            ◉ %s is no longer linked to your profile

            ● ─── ◉ ─── ○
            """.formatted(target);
    }

    public static String formatEmailLinked(String email) {

        return """
            \n
            ⛩ KAIZEN COMPANION
            ━━━━━━━━━━━━━━━━━━━

            ✓ EMAIL LINKED!

            ✉ %s

            ● ─── ◉ ─── ○
            """.formatted(email);
    }

    public static String formatQueue(List<AnalysisJobEntity> jobs) {
        if (jobs.isEmpty()) {
            return """
                \n
                ✓ QUEUE IS EMPTY

                No pending analyses.

                ● ─── ◉ ─── ○
                """;
        }

        StringBuilder builder = new StringBuilder(
            """
            \n
            ◉ KAIZEN QUEUE
            ━━━━━━━━━━━━━━━━━━━

            ⏳ Pending analyses: %d

            """.formatted(jobs.size()));

        for (int index = 0; index < jobs.size(); index++) {
            AnalysisJobEntity job = jobs.get(index);

            String status = switch (job.getJobStatus()) {
                case ANALYSIS_REQUESTED -> "◌ Requested";
                case IN_QUEUE -> "⏳ In queue";
                case COMPLETED -> "✓ Completed";
                default -> "◉ " + job.getJobStatus();
            };

            builder.append("""
                %d. %s
                   ID: %s

                """.formatted(
                    index + 1,
                    status,
                    job.getCorrelationId()
            ));
        }

        return builder.toString();
    }

    public static String formatLinkGoogle(String url) {
        return "Click on the following link to connect: \n" + url;
    }

    public static String resignPrompt() {
        return """
            \n
            ⏳ CANCEL ANALYSIS
            ━━━━━━━━━━━━━━━━━━━

            Select the jobs you want to cancel,
            then tap Cancel selected.
            """;
    }

    public static String resignNoActiveJobs() {
        return """
            \n
            ✓ NOTHING TO CANCEL

            You have no pending analyses.

            ● ─── ◉ ─── ○
            """;
    }

    public static String jobOptionLabel(AnalysisJobEntity job) {
        String shortId = job.getCorrelationId().toString().substring(0, 8);

        String status = switch (job.getJobStatus()) {
            case ANALYSIS_REQUESTED -> "Requested";
            case IN_QUEUE -> "In queue";
            default -> job.getJobStatus().toString();
        };

        return shortId + " — " + status;
    }

    public static String resignConfirmation(List<AnalysisJobEntity> cancelled, List<AnalysisJobEntity> failed) {
        if (cancelled.isEmpty() && failed.isEmpty()) {
            return """
                \n
                ◌ NOTHING SELECTED

                No job was cancelled.

                ● ─── ◉ ─── ○
                """;
        }

        StringBuilder builder = new StringBuilder("""
            \n
            ✓ CANCELLATION COMPLETE
            ━━━━━━━━━━━━━━━━━━━━━━━

            """);

        for (AnalysisJobEntity job : cancelled) {
            builder.append("  ✓ ").append(jobOptionLabel(job)).append("\n");
        }

        if (!failed.isEmpty()) {
            builder.append("\nCould not cancel:\n");
            for (AnalysisJobEntity job : failed) {
                builder.append("  ✕ ").append(jobOptionLabel(job)).append("\n");
            }
        }

        return builder.toString();
    }

    public static String selectionExpired() {
        return """
            \n
            ⌛ SESSION EXPIRED

            You took too long to pick an option.

            Run the command again to try once more.

            ● ─── ◌ ─── ○
            """;
    }

    public static String unlinkPrompt() {
        return """
            \n
            ⛩ UNLINK ACCOUNTS
            ━━━━━━━━━━━━━━━━━━━

            Select what you want to unlink,
            then tap Unlink selected.
            """;
    }

    public static String unlinkNoLinkedAccounts() {
        return """
            \n
            ✓ NOTHING LINKED

            You have no linked accounts or email.

            ● ─── ◉ ─── ○
            """;
    }

    public static String unlinkOptionLabel(String target) {
        return switch (target) {
            case "email" -> "Email";
            case "ogs" -> "OGS account";
            case "drive" -> "Google Drive";
            default -> target;
        };
    }

    public static String unlinkConfirmation(List<String> targets) {
        if (targets.isEmpty()) {
            return """
                \n
                ◌ NOTHING SELECTED

                No account was unlinked.

                ● ─── ◉ ─── ○
                """;
        }

        StringBuilder builder = new StringBuilder("""
            \n
            ✓ UNLINKED
            ━━━━━━━━━━━

            """);

        for (String target : targets) {
            builder.append("  ✓ ").append(unlinkOptionLabel(target)).append("\n");
        }

        return builder.toString();
    }

    public static String noHistory() {
        return """
            \n
            ✓ NO HISTORY YET

            You haven't analysed any games yet.

            ● ─── ◉ ─── ○
            """;
    }

    }
