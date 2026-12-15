package org.androidguardian.app;

/** Source coordinates of the three approved artworks in drawable-nodpi. */
final class GuardianPanel {
    static final int FIRST=5;
    static final String[] NAMES={"Esmeralda","Titanium Blue","Aurora"};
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
    private GuardianPanel(){}
}