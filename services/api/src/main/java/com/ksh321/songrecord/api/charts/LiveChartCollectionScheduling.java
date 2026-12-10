package com.ksh321.songrecord.api.charts;

import com.ksh321.songrecord.api.songs.CandidateVerifier.Brand;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/** One worker collects six scopes daily at 13:00 Asia/Seoul and catches missed runs on startup. */
@Configuration(proxyBeanMethods=false) @EnableScheduling
@Profile("(staging | prod) & !dev & !bootstrap")
@ConditionalOnProperty(prefix="songrecord.charts",name={"live-enabled","storage-approved","scheduling-enabled"},havingValue="true")
public class LiveChartCollectionScheduling {
    private final ChartCollection collection;
    private final ChartQuery query;
    private final ThreadPoolTaskScheduler scheduler;
    private final long initial;
    public LiveChartCollectionScheduling(ChartCollection collection,long delay,long initial){this(collection,null,null,delay,initial);}
    @Autowired public LiveChartCollectionScheduling(ChartCollection collection,ChartQuery query,
            @Qualifier("chartLiveScheduler") ThreadPoolTaskScheduler scheduler,
            @Value("${songrecord.charts.live-fixed-delay-ms:21600000}")long delay,
            @Value("${songrecord.charts.live-initial-delay-ms:5000}")long initial){
        if(delay<300000 || delay>86400000 || initial<1000 || initial>300000)throw new IllegalArgumentException("Invalid chart collection schedule");
        this.collection=collection;this.query=query;this.scheduler=scheduler;this.initial=initial;
    }
    @Bean static ThreadPoolTaskScheduler chartLiveScheduler(){var scheduler=new ThreadPoolTaskScheduler();scheduler.setPoolSize(1);scheduler.setThreadNamePrefix("chart-live-");return scheduler;}
    @EventListener(ApplicationReadyEvent.class) public void catchUp(){if(scheduler!=null)scheduler.schedule(this::tick,Instant.now().plusMillis(initial));}
    @Scheduled(cron=ChartRefreshSchedule.CRON,zone="Asia/Seoul",scheduler="chartLiveScheduler")
    public void tick(){for(var brand:Brand.values())for(var period:ChartScope.Period.values()){
        try{var scope=new ChartScope(brand,period);boolean needed=true;
            if(query!=null){try{needed=query.read(scope).fetchedAt().isBefore(ChartRefreshSchedule.last(Instant.now()));}
                catch(com.ksh321.songrecord.api.web.ApiException absent){if(!"CHART_SOURCE_UNAVAILABLE".equals(absent.code()))throw absent;}}
            if(needed)collection.run(scope);
        }
        catch(RuntimeException failure){org.slf4j.LoggerFactory.getLogger(LiveChartCollectionScheduling.class).warn("chart_live_collection_failed brand={} period={}",brand,period);}
    }}
}
