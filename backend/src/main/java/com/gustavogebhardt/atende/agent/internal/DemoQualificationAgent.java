package com.gustavogebhardt.atende.agent.internal;

import com.gustavogebhardt.atende.agent.QualificationRequest;
import com.gustavogebhardt.atende.agent.QualificationResult;
import com.gustavogebhardt.atende.settings.AgentSettings;
import com.gustavogebhardt.atende.settings.AgentSettingsService;
import com.gustavogebhardt.atende.shared.DemoLocale;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class DemoQualificationAgent {

    static final String DEFAULT_GREETING_PT =
            "Olá! Sou a assistente do Ateliê Lume. Posso ajudar com orçamento, visita ao showroom ou um projeto de iluminação. Como posso te chamar e o que você procura?";
    static final String DEFAULT_GREETING_EN =
            "Hello! I'm the Ateliê Lume assistant. I can help with a quote, a showroom visit, or a lighting project. What should I call you, and what are you looking for?";

    private static final Pattern MONEY = Pattern.compile(
            "(?:ate\\s+|up to\\s+)?(?:r\\$\\s*)?\\d+(?:[\\.,]\\d+)?(?:\\s*(?:mil|k|thousand))?",
            Pattern.CASE_INSENSITIVE
    );

    /** Numbers that are not money: "30 dias", "11h", "80 m2". */
    private static final Pattern MEASURE = Pattern.compile(
            "\\d+\\s*(?:dias?|days?|semanas?|weeks?|mes(?:es)?|months?|h|hs|horas?|hours?|m2|m²|metros?)\\b"
    );

    private static final Pattern PERSON = Pattern.compile(
            "\\b(?:falar|conversar|fala|atendimento) com (?:(?:um|uma|algum|alguma|o|a) )?(?:pessoa|humano|atendente|alguem|vendedora?|especialista)\\b"
                    + "|\\batendente human[oa]\\b"
                    + "|\\b(?:quero|preciso de) (?:um|uma) (?:pessoa|humano|atendente)\\b"
                    + "|\\b(?:talk|speak|chat) (?:to|with) (?:(?:a|an|the) )?(?:real )?(?:person|human|agent|someone|somebody|representative|specialist)\\b"
    );

    private final AgentSettingsService settingsService;

    public DemoQualificationAgent(AgentSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    public QualificationResult qualify(QualificationRequest request) {
        AgentSettings settings = settingsService.current();
        boolean english = DemoLocale.english(request.locale());
        String corpus = customerCorpus(request);

        String intent = detectIntent(corpus);
        String budget = detectBudget(corpus, english);
        String timeline = detectTimeline(corpus);
        int score = score(intent, budget, timeline, corpus);
        boolean complete = intent != null && budget != null && timeline != null;
        String summary = buildSummary(request.customerName(), intent, budget, timeline, english);
        boolean personRequested = asksForPerson(request.latestMessage());
        String reply = personRequested
                ? personReply(settings, english)
                : nextReply(settings, intent, budget, timeline, complete, score, english);
        return new QualificationResult(intent, budget, timeline, score, summary, reply, complete, personRequested, "DEMO");
    }

    static boolean asksForPerson(String message) {
        return PERSON.matcher(normalize(message)).find();
    }

    private static String personReply(AgentSettings settings, boolean english) {
        return english
                ? "Of course. Someone from " + settings.businessName() + " will continue with you here."
                : "Claro. Uma pessoa do " + settings.businessName() + " vai continuar com você por aqui.";
    }

    private String detectIntent(String corpus) {
        if (containsAny(corpus, "orcamento", "preco", "valor", "quanto custa", "quote", "budget", "how much", "price", "cost")) {
            return "ORCAMENTO";
        }
        if (containsAny(corpus, "visita", "agendar", "conhecer o showroom", "horario", "visit", "showroom", "appointment")) {
            return "VISITA";
        }
        if (containsAny(corpus, "problema", "defeito", "garantia", "suporte", "quebr", "support", "warranty", "broken", "stopped working")) {
            return "SUPORTE";
        }
        if (containsAny(corpus, "comprar", "fechar", "pedido", "quero levar", "purchase", "buy", "order")) {
            return "COMPRA";
        }
        if (containsAny(corpus, "catalogo", "colecao", "luminaria", "projeto", "iluminacao", "catalog", "collection", "lamp", "project", "lighting")) {
            return "PROJETO";
        }
        return null;
    }

    private String detectBudget(String corpus, boolean english) {
        Matcher matcher = MONEY.matcher(MEASURE.matcher(corpus).replaceAll(" "));
        String best = null;
        while (matcher.find()) {
            String candidate = matcher.group().replaceAll("\\s+", " ").trim();
            if (best == null || candidate.length() > best.length()) {
                best = candidate;
            }
        }
        if (best != null && !best.matches("\\d{4}")) {
            return formatBudget(best, english);
        }
        if (containsAny(corpus, "sem limite", "investimento alto", "premium", "no limit", "high investment")) {
            return "premium";
        }
        if (containsAny(corpus, "barato", "economico", "em conta", "cheap", "affordable", "budget range")) {
            return "economico";
        }
        return null;
    }

    private String detectTimeline(String corpus) {
        if (containsAny(corpus, "urgente", "hoje", "amanha", "essa semana", "esta semana", "asap",
                "urgent", "today", "tomorrow", "this week")) {
            return "URGENTE";
        }
        if (containsAny(corpus, "este mes", "esse mes", "30 dias", "proximas semanas",
                "this month", "30 days", "next few weeks", "coming weeks")) {
            return "ESTE_MES";
        }
        if (containsAny(corpus, "semestre", "mais pra frente", "sem pressa", "ano que vem", "depois",
                "later", "no rush", "next year", "flexible", "whenever")) {
            return "FLEXIVEL";
        }
        if (containsAny(corpus, "reforma", "obra", "inauguracao", "renovation", "construction", "the build", "remodel")) {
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
        if (containsAny(corpus, "sala", "quarto", "escritorio", "varanda", "cozinha", "apartamento",
                "living room", "bedroom", "office", "balcony", "kitchen", "apartment", "dining room")) {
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
        double value = parseAmount(amount.group(1));
        String lower = budget.toLowerCase(Locale.ROOT);
        if (lower.contains("mil") || lower.contains("thousand") || lower.endsWith("k") || lower.contains(" k")) {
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

    /** "10.000" and "10,000" are ten thousand; "1.5" and "1,5" are one and a half. */
    private static double parseAmount(String amount) {
        return amount.matches("\\d+[.,]\\d{3}")
                ? Double.parseDouble(amount.replaceAll("[.,]", ""))
                : Double.parseDouble(amount.replace(',', '.'));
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

    private String nextReply(
            AgentSettings settings,
            String intent,
            String budget,
            String timeline,
            boolean complete,
            int score,
            boolean english
    ) {
        if (complete && score >= settings.qualificationThreshold()) {
            if (english) {
                return "Thanks for the details. I'll pass your conversation to a specialist at "
                        + settings.businessName() + " to continue.";
            }
            return "Obrigado pelas informações. Vou encaminhar seu atendimento para um especialista do "
                    + settings.businessName() + " continuar a conversa.";
        }
        if (intent == null) {
            return greetingFor(settings, english);
        }
        if (budget == null) {
            return english
                    ? "Great. So I can suggest the right pieces, what investment range do you have in mind for this project?"
                    : "Perfeito. Para eu indicar as peças certas, qual faixa de investimento você imagina para este projeto?";
        }
        if (timeline == null) {
            return english
                    ? "Noted. And what's the ideal timeline — something urgent, still this month, or more flexible?"
                    : "Anotado. E qual o prazo ideal — algo urgente, ainda neste mês, ou com mais flexibilidade?";
        }
        return english
                ? "I can continue with those details. Could you tell me a bit more about the room or the style you're looking for?"
                : "Consigo seguir com esses dados. Pode me contar um pouco mais sobre o ambiente ou o estilo que você procura?";
    }

    static String greetingFor(AgentSettings settings, boolean english) {
        String greeting = settings.greeting();
        if (!english) {
            return greeting;
        }
        if (greeting == null || greeting.isBlank() || isDefaultGreeting(greeting)) {
            return DEFAULT_GREETING_EN;
        }
        return greeting;
    }

    static boolean isDefaultGreeting(String greeting) {
        return DEFAULT_GREETING_PT.equals(greeting) || DEFAULT_GREETING_EN.equals(greeting);
    }

    private String buildSummary(String name, String intent, String budget, String timeline, boolean english) {
        if (english) {
            return buildEnglishSummary(name, intent, budget, timeline);
        }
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
            summary.append(". O orçamento informado é ").append(budgetPhrase(budget, false));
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

    private String buildEnglishSummary(String name, String intent, String budget, String timeline) {
        String who = name == null || name.isBlank() ? "The customer" : name;
        if (intent == null && budget == null && timeline == null) {
            return who + " has not said what they are looking for, and has not mentioned a budget or timeline.";
        }
        StringBuilder summary = new StringBuilder(who);
        if (intent != null) {
            summary.append(" ").append(intentPhraseEn(intent));
        } else {
            summary.append(" has not made the request clear yet");
        }
        if (budget != null) {
            summary.append(". The budget given is ").append(budgetPhrase(budget, true));
        } else {
            summary.append(". They have not mentioned a budget yet");
        }
        if (timeline != null) {
            summary.append(". ").append(capitalize(timelinePhraseEn(timeline)));
        } else {
            summary.append(". They have not set a timeline yet");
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

    private static String intentPhraseEn(String intent) {
        return switch (intent) {
            case "ORCAMENTO" -> "asked for a quote";
            case "VISITA" -> "wants to visit the showroom";
            case "SUPORTE" -> "asked for support";
            case "COMPRA" -> "wants to complete a purchase";
            case "PROJETO" -> "is putting together a lighting project";
            default -> "talked about " + intent.toLowerCase(Locale.ROOT);
        };
    }

    private static String budgetPhrase(String budget, boolean english) {
        return switch (budget) {
            case "premium" -> english ? "a high investment" : "investimento alto";
            case "economico" -> english ? "a more affordable range" : "uma faixa mais econômica";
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

    private static String timelinePhraseEn(String timeline) {
        return switch (timeline) {
            case "URGENTE" -> "needs this resolved urgently";
            case "ESTE_MES" -> "wants this resolved still this month";
            case "FLEXIVEL" -> "has a more flexible timeline";
            case "COM_A_OBRA" -> "is following the construction schedule";
            default -> "gave the timeline " + timeline.toLowerCase(Locale.ROOT);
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
        return formatBudget(raw, false);
    }

    static String formatBudget(String raw, boolean english) {
        String value = raw.replaceFirst("(?i)^(ate|up to)\\s+", "").trim();
        Matcher amount = Pattern.compile("(\\d+(?:[\\.,]\\d+)?)(?:\\s*(mil|k|thousand))?", Pattern.CASE_INSENSITIVE)
                .matcher(value);
        if (!amount.find()) {
            return raw;
        }
        String number = amount.group(1);
        String unit = amount.group(2);
        if (unit != null) {
            return english ? "R$ " + number + " thousand" : "R$ " + number + " mil";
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
