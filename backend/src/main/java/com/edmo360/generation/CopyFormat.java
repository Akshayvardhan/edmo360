package com.edmo360.generation;

import com.edmo360.planning.Channel;

/** What is being written: an ad for one channel, the landing page or the registration form. */
public record CopyFormat(Type type, Channel channel) {

    public enum Type { AD, LANDING_PAGE, REGISTRATION_FORM }

    public static CopyFormat ad(Channel channel) {
        return new CopyFormat(Type.AD, channel);
    }

    public static CopyFormat landingPage() {
        return new CopyFormat(Type.LANDING_PAGE, null);
    }

    public static CopyFormat registrationForm() {
        return new CopyFormat(Type.REGISTRATION_FORM, null);
    }

    /** The key used by the compliance limits. */
    public String key() {
        return type == Type.AD ? channel.name() : type.name();
    }
}
