package com.gustavogebhardt.atende.agent.internal;

import com.gustavogebhardt.atende.agent.QualificationRequest;
import com.gustavogebhardt.atende.agent.QualificationResult;
import com.gustavogebhardt.atende.settings.AgentSettings;
import com.gustavogebhardt.atende.settings.AgentSettingsService;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class DemoQualificationAgent {

    private static final Pattern MONEY = Pattern.compile(
            "(?:ate\\s+)?(?:r\\$\\s*)?\\d+(?:[\\.,]\\d+)?(?:\\s*(?:mil|k))?",
            Pattern.CASE_INSENSITIVE
    );

    private final AgentSettingsService settingsService;

    public DemoQualificationAgent(AgentSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    public QualificationResult qualify(QualificationRequest request) {
        AgentSettings settings = settingsService.current();
        String corpus = customerCorpus(request);

        String intent = detectIntent(corpus);
        String budget = detectBudget(corpus);
        String timeline = detectTimeline(corpus);
        int score = score(intent, budget, timeline, corpus);
        boolean complete = intent != null && budget != null && timeline != null;
        String summary = buildSummary(request.customerName(), intent, budget, timeline);
        String reply = nextReply(settings, intent, budget, timeline, complete, score);
        return new QualificationResult(intent, budget, timeline, score, summary, reply, complete, "DEMO");
    }

    private String detectIntent(String corpus) {
        if (containsAny(corpus, "orcamento", "preco", "valor", "quanto custa", "quote", "budget")) {
            return "ORCAMENTO";
        }
        if (containsAny(corpus, "visita", "agendar", "conhecer o showroom", "horario", "visit")) {
            return "VISITA";
        }
        if (containsAny(corpus, "problema", "defeito", "garantia", "suporte", "quebr", "support")) {
            return "SUPORTE";
        }
        if (containsAny(corpus, "comprar", "fechar", "pedido", "quero levar", "purchase")) {
            return "COMPRA";
        }
        if (containsAny(corpus, "catalogo", "colecao", "luminaria", "projeto", "iluminacao")) {
            return "PROJETO";
        }
        return null;
    }

    private String detectBudget(String corpus) {
        Matcher matcher = MONEY.matcher(corpus);
        String best = null;
        while (matcher.find()) {
            String candidate = matcher.group().replaceAll("\\s+", " ").trim();
            if (best == null || candidate.length() > best.length()) {
                best = candidate;
            }
        }
        if (best != null && !best.matches("\\d{4}")) {
            return formatBudget(best);
        }
        if (containsAny(corpus, "sem limite", "investimento alto", "premium")) {
            return "premium";
        }
        if (containsAny(corpus, "barato", "economico", "em conta")) {
            return "economico";
        }
        return null;
    }

    private String detectTimeline(String corpus) {
        if (containsAny(corpus, "urgente", "hoje", "amanha", "essa semana", "esta semana", "asap")) {
            return "URGENTE";
        }
        if (containsAny(corpus, "este mes", "esse mes", "30 dias", "proximas semanas")) {
            return "ESTE_MES";
        }
        if (containsAny(corpus, "semestre", "mais pra frente", "sem pressa", "ano que vem", "depois")) {
            return "FLEXIVEL";
        }
        if (containsAny(corpus, "reforma", "obra", "inauguracao")) {
            return "COM_A_OBRA";
        }
        return null;
    }

    private int score(String intent, String budget, String timeline, String corpus) {
        int score = 12;
        if (intent != null) {
            score += 18;
        }
        score += budgetPoints(budget);
        score += timelinePoints(timeline);
        if ("ORCAMENTO".equals(intent) || "COMPRA".equals(intent) || "PROJETO".equals(intent)) {
            score += 6;
        }
        if (corpus.length() > 40) {
            score += 4;
        }
        if (corpus.length() > 110) {
            score += 3;
        }
        if (containsAny(corpus, "sala", "quarto", "escritorio", "varanda", "cozinha", "apartamento")) {
            score += 3;
        }
        if (intent != null && budget != null && timeline != null) {
            score += 4;
        }
        return Math.min(score, 96);
    }

    private int budgetPoints(String budget) {
        if (budget == null) {
            return 0;
        }
        if ("premium".equals(budget)) {
            return 20;
        }
        if ("economico".equals(budget)) {
            return 8;
        }
        Matcher amount = Pattern.compile("(\\d+(?:[\\.,]\\d+)?)").matcher(budget);
        if (!amount.find()) {
            return 10;
        }
        double value = Double.parseDouble(amount.group(1).replace(',', '.'));
        if (budget.toLowerCase(Locale.ROOT).contains("mil")) {
            value *= 1000;
        }
        if (value >= 15000) {
            return 22;
        }
        if (value >= 8000) {
            return 16;
        }
        if (value >= 4000) {
            return 12;
        }
        return 8;
    }

    private int timelinePoints(String timeline) {
        if (timeline == null) {
            return 0;
        }
        return switch (timeline) {
            case "URGENTE" -> 16;
            case "ESTE_MES" -> 13;
            case "COM_A_OBRA" -> 10;
            case "FLEXIVEL" -> 7;
            default -> 6;
        };
    }

    private String nextReply(AgentSettings settings, String intent, String budget, String timeline, boolean complete, int score) {
        if (complete && score >= settings.qualificationThreshold()) {
            return "Obrigado pelas informações. Vou encaminhar seu atendimento para um especialista do "
                    + settings.businessName() + " continuar a conversa.";
        }
        if (intent == null) {
            return settings.greeting();
        }
        if (budget == null) {
            return "Perfeito. Para eu indicar as peças certas, qual faixa de investimento você imagina para este projeto?";
        }
        if (timeline == null) {
            return "Anotado. E qual o prazo ideal — algo urgente, ainda neste mês, ou com mais flexibilidade?";
        }
        return "Consigo seguir com esses dados. Pode me contar um pouco mais sobre o ambiente ou o estilo que você procura?";
    }

    private String buildSummary(String name, String intent, String budget, String timeline) {
        String who = name == null || name.isBlank() ? "O cliente" : name;
        if (intent == null && budget == null && timeline == null) {
            return who + " ainda não disse o que procura, nem falou de orçamento ou prazo.";
        }
        StringBuilder summary = new StringBuilder(who);
        if (intent != null) {
            summary.append(" ").append(intentPhrase(intent));
        } else {
            summary.append(" ainda não deixou claro o que procura");
        }
        if (budget != null) {
            summary.append(". O orçamento informado é ").append(budgetPhrase(budget));
        } else {
            summary.append(". Ainda não falou de orçamento");
        }
        if (timeline != null) {
            summary.append(". ").append(capitalize(timelinePhrase(timeline)));
        } else {
            summary.append(". Ainda não definiu o prazo");
        }
        summary.append(".");
        return summary.toString();
    }

    private static String intentPhrase(String intent) {
        return switch (intent) {
            case "ORCAMENTO" -> "pediu um orçamento";
            case "VISITA" -> "quer visitar o showroom";
            case "SUPORTE" -> "pediu suporte";
            case "COMPRA" -> "quer fechar uma compra";
            case "PROJETO" -> "está montando um projeto de iluminação";
            default -> "falou sobre " + intent.toLowerCase(Locale.ROOT);
        };
    }

    private static String budgetPhrase(String budget) {
        return switch (budget) {
            case "premium" -> "investimento alto";
            case "economico" -> "uma faixa mais econômica";
            default -> budget;
        };
    }

    private static String capitalize(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static String timelinePhrase(String timeline) {
        return switch (timeline) {
            case "URGENTE" -> "precisa resolver com urgência";
            case "ESTE_MES" -> "quer resolver ainda neste mês";
            case "FLEXIVEL" -> "tem um prazo mais flexível";
            case "COM_A_OBRA" -> "acompanha o andamento da obra";
            default -> "informou o prazo " + timeline.toLowerCase(Locale.ROOT);
        };
    }

    private static String customerCorpus(QualificationRequest request) {
        StringBuilder builder = new StringBuilder();
        for (String line : request.history()) {
            if (isCustomerText(line)) {
                builder.append(stripSpeaker(line)).append(' ');
            }
        }
        builder.append(request.latestMessage() == null ? "" : request.latestMessage());
        return normalize(builder.toString());
    }

    private static boolean isCustomerText(String line) {
        String upper = line.toUpperCase(Locale.ROOT);
        return !(upper.startsWith("AI:") || upper.startsWith("AGENT:") || upper.startsWith("SYSTEM:"));
    }

    private static String stripSpeaker(String line) {
        int colon = line.indexOf(':');
        if (colon > 0 && colon < 16) {
            return line.substring(colon + 1);
        }
        return line;
    }

    static String formatBudget(String raw) {
        String value = raw.replaceFirst("(?i)^ate\\s+", "").trim();
        Matcher amount = Pattern.compile("(\\d+(?:[\\.,]\\d+)?)(?:\\s*(mil|k))?", Pattern.CASE_INSENSITIVE).matcher(value);
        if (!amount.find()) {
            return raw;
        }
        String number = amount.group(1);
        String unit = amount.group(2);
        if (unit != null) {
            return "R$ " + number + " mil";
        }
        return "R$ " + number;
    }

    static String normalize(String value) {
        String lower = value == null ? "" : value.toLowerCase(Locale.ROOT);
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "");
    }

    private static boolean containsAny(String corpus, String... needles) {
        for (String needle : needles) {
            if (corpus.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
