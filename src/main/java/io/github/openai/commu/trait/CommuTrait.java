package io.github.openai.commu.trait;

import net.citizensnpcs.api.persistence.Persist;
import net.citizensnpcs.api.trait.Trait;

public final class CommuTrait extends Trait {
    @Persist("key")
    private String key = "";

    public CommuTrait() {
        super("commu");
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }
}
