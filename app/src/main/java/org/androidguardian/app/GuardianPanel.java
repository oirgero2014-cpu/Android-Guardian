package org.androidguardian.app;

/** Source coordinates of the three approved artworks in drawable-nodpi. */
final class GuardianPanel {
    static final int FIRST=5;
    static final String[] NAMES={"Esmeralda NX","Titanium Blue NX","Aurora NX"};
    static final int[][] CUTS={
        {852,1846,96,545,676,844,1058,1254,1452,1646},
        {898,1752,86,519,638,784,989,1183,1385,1573},
        {909,1731,78,464,589,738,965,1176,1393,1565}
    };
    static int index(int preference){
        int i=preference-FIRST;
        return i>=0&&i<NAMES.length?i:-1;
    }
    static int preference(int index){
        if(index<0||index>=NAMES.length)throw new IllegalArgumentException();
        return FIRST+index;
    }
    static int upgrade(int old){
        if(index(old)>=0)return old;
        if(old==3)return preference(2); // Violet to Aurora.
        if(old==2)return preference(1); // Light glass to Titanium Blue.
        return preference(0);
    }
    static int choice(int row){
        return row<NAMES.length?preference(row):row-NAMES.length;
    }
    // Two distinct home artworks share the existing Esmeralda palette and preference ID.
    // Watch, Bluetooth and all the other theme lists keep their original numbering.
    static final String SHIELD_KEY="home_shield_a";
    static int homePreference(int row){
        return row==0?FIRST:choice(row-1);
    }
    static boolean homeSelected(int row,int preference,boolean shield){
        return homePreference(row)==preference && (preference!=FIRST || (row==0)==shield);
    }
    static int base(int theme){return new int[]{0xff001810,0xff03172e,0xff160c30}[theme];}
    static int accent(int theme){return new int[]{0xff53fbb1,0xff52d8ff,0xffe0a0ff}[theme];}
    private GuardianPanel(){}
}