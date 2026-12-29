package antan.advancedbingo.config;

public final class ClientConfig implements BingoConfig {
    public Visual visual = new Visual();
    public Audio audio = new Audio();

    public static final class Visual {
        public boolean showHud = true;
        public int hudMargin = 6;
        public int popupSeconds = 3;
    }

    public static final class Audio {
        public boolean playSounds = true;
    }

    @Override
    public void validate() {
        if (visual == null) {
            visual = new Visual();
        }
        if (audio == null) {
            audio = new Audio();
        }
        visual.hudMargin = Math.clamp(visual.hudMargin, 0, 100);
        visual.popupSeconds = Math.clamp(visual.popupSeconds, 1, 15);
    }
}
