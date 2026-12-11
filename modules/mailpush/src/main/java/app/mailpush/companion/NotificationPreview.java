package app.mailpush.companion;

import org.json.JSONObject;

/**
 * Presentation policy only: validation/decryption and account checks happen
 * before this is called. No message content is persisted by this class.
 */
final class NotificationPreview {
    static final String APP_TITLE = "Proton Mail";
    static final String NEW_MAIL = "You have new mail";
    static final String TEST = "Encrypted test received";

    static final class Content {
        final String title;
        final String text;
        final String accountLabel;
        final boolean preview;

        private Content(String title, String text, String accountLabel, boolean preview) {
            this.title = title;
            this.text = text;
            this.accountLabel = accountLabel;
            this.preview = preview;
        }
    }

    private NotificationPreview() { }

    enum Detail {
        SENDER_AND_SUBJECT("show_previews"),
        ACCOUNT_ADDRESS("show_account_address");

        final String key;
        Detail(String key) { this.key = key; }

        boolean enabled(JSONObject profile) {
            // Only an explicit local choice opts in, including after an upgrade.
            return profile != null && Boolean.TRUE.equals(profile.opt(key));
        }
    }

    static Content generic(JSONObject event) {
        return new Content(APP_TITLE, "test".equals(event.optString("type")) ? TEST : NEW_MAIL, "", false);
    }

    static Content content(JSONObject event, JSONObject profile) {
        if (!"new_mail".equals(event.optString("type"))) return generic(event);
        String address = Detail.ACCOUNT_ADDRESS.enabled(profile) ? clean(profile.opt("label"), 160) : "";
        Content basicMail = new Content(APP_TITLE, NEW_MAIL, address, false);
        if (!Detail.SENDER_AND_SUBJECT.enabled(profile)) return basicMail;
        String sender = clean(event.opt("sender"), 160);
        String subject = clean(event.opt("subject"), 240);
        if (sender.isEmpty() && subject.isEmpty()) return basicMail;
        return new Content(sender.isEmpty() ? "New message" : sender,
            subject.isEmpty() ? "(No subject)" : subject,
            address, true);
    }

    private static String clean(Object value, int limit) {
        if (!(value instanceof String)) return "";
        // Framework notification builders receive plain strings, never HTML or
        // Spanned text. Strip line/bidi controls and bound even local labels.
        String text = EventPolicy.safeText((String) value).trim();
        if (text.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))) return "";
        return text.codePointCount(0, text.length()) <= limit
            ? text : text.substring(0, text.offsetByCodePoints(0, limit));
    }
}
