package org.androidguardian.app;

/** The Booster appearance is independent from all other Guardian panels. */
final class BoosterPanelStyle {
    static final String KEY="booster_panel_appearance";
    static final int[] ORDER={2,0,1}; // Aurora, Esmeralda, Titanium (approved reference).
    static int resolve(int saved,int global){
        int local=GuardianPanel.index(saved);
        return local>=0?local:GuardianPanel.index(GuardianPanel.upgrade(global));
    }
    private BoosterPanelStyle(){}
}
