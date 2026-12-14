package com.mokxa.joget.customlink;

import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

import java.util.ArrayList;
import java.util.Collection;

public class Activator implements BundleActivator {

    public static final String VERSION = "1.0.0";
    static final String MESSAGES = "messages/customlink";

    protected Collection<ServiceRegistration> registrationList;

    @Override
    public void start(BundleContext context) {
        registrationList = new ArrayList<>();
        registrationList.add(context.registerService(CustomLinkMenu.class.getName(), new CustomLinkMenu(), null));
        registrationList.add(context.registerService(CustomLinkField.class.getName(), new CustomLinkField(), null));
        registrationList.add(context.registerService(CustomLinkFormatter.class.getName(), new CustomLinkFormatter(), null));
    }

    @Override
    public void stop(BundleContext context) {
        for (ServiceRegistration registration : registrationList) {
            registration.unregister();
        }
    }
}
