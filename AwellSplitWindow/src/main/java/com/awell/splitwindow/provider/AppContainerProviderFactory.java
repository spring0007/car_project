package com.awell.splitwindow.provider;

import android.content.Context;

public class AppContainerProviderFactory {
    public IAppContainerProvider getAppContainerProvider(ProviderType providerType, Context context) {
        switch (providerType) {
            case MulitAppContainer:
                return new MultiAppContainerProvider(context);
            case MulitSplitWindow:
                return new MultiSplitWindowProvider(context);
            default:
                return new SingleAppContainerProvider(context);
        }
    }
}
