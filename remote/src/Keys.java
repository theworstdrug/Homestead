package com.homestead.launcher;

final class Keys {
    static String command(String label){
        if(label.equals("Connect"))return "echo ready";
        if(label.equals("Home"))return "am start -n com.homestead.launcher/.MainActivity";
        if(label.equals("Settings"))return "am start -a android.settings.SETTINGS";
        String[] labels={"▲","▼","◀","▶","OK","Back","Menu","Rewind","Play / II","Forward","Vol −","Mute","Vol +"};
        int[] keys={19,20,21,22,23,4,82,89,85,90,25,164,24};
        for(int i=0;i<keys.length;i++)if(labels[i].equals(label))return "input keyevent "+keys[i];
        throw new IllegalArgumentException();
    }
}
