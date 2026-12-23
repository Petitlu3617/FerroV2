package com.jappstudio.ferro.essai;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        registerPlugin(ReposPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
