package org.allthegoodstuff.ebaytools.config;


import java.io.File;
import org.apache.commons.configuration2.YAMLConfiguration;
import org.apache.commons.configuration2.builder.FileBasedConfigurationBuilder;
import org.apache.commons.configuration2.builder.fluent.Parameters;
import org.apache.commons.configuration2.ex.ConfigurationException;

import javax.inject.Inject;

public class ApacheYamlShoppingConfig implements ShoppingConfig {

    private final YAMLConfiguration config;

    @Inject
    public ApacheYamlShoppingConfig() {
        Parameters params = new Parameters();
        FileBasedConfigurationBuilder<YAMLConfiguration> builder =
                new FileBasedConfigurationBuilder<>(YAMLConfiguration.class)
                        .configure(params.hierarchical()
                                .setFileName("config.yaml"));

        try {
            config = builder.getConfiguration();
        } catch (ConfigurationException e) {
            throw new RuntimeException("Failed to initialize configuration from configuration file", e);
        }
    }

    @Override
    public String mainTableName() {
        return config.getString("mainTableName");
    }

    @Override
    public String dbDriverName() {
        return config.getString("dbDriverName");
    }

    @Override
    public String logoImageFilename() {
        return config.getString("logoImageFilename");
    }

    @Override
    public String baseApiUri() {
        return config.getString("baseApiUri");
    }

    @Override
    public String apiVersion() {
        return config.getString("apiVersion");
    }

    @Override
    public String appID() {
        return config.getString("appid");
    }

    @Override
    public String certID() {
        return config.getString("certid");
    }

    @Override
    public String callname() {
        return config.getString("getItemCallname");
    }

    @Override
    public String itemStatusCallname() {
        return config.getString("itemStatusCallname");
    }

    @Override
    public String rsEncoding() {
        return config.getString("rsEncoding");
    }

    @Override
    public String siteid() {
        return config.getString("siteid");
    }

    @Override
    public String includeSelector() {
        return config.getString("includeSelector");
    }

    @Override
    public String getProperty(String key) {
        return config.getString(key);
    }
}
