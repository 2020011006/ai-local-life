package com.example.locallife.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("app.cache")
public class CacheProperties {
    private Duration logicalTtl = Duration.ofMinutes(10);
    private Duration physicalTtl = Duration.ofHours(2);
    private Duration nullTtl = Duration.ofMinutes(2);
    private long maximumSize = 10_000;

    public Duration getLogicalTtl() { return logicalTtl; }
    public void setLogicalTtl(Duration logicalTtl) { this.logicalTtl = logicalTtl; }
    public Duration getPhysicalTtl() { return physicalTtl; }
    public void setPhysicalTtl(Duration physicalTtl) { this.physicalTtl = physicalTtl; }
    public Duration getNullTtl() { return nullTtl; }
    public void setNullTtl(Duration nullTtl) { this.nullTtl = nullTtl; }
    public long getMaximumSize() { return maximumSize; }
    public void setMaximumSize(long maximumSize) { this.maximumSize = maximumSize; }
}

