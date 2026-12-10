package com.ksh321.songrecord.api.charts;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import static org.assertj.core.api.Assertions.assertThat;
class ChartRefreshScheduleTests {
 @Test void dailyKoreanTimeHandlesBoundaryAndRollover() throws Exception {
  assertThat(ChartRefreshSchedule.next(Instant.parse("2026-10-29T03:59:59Z"))).isEqualTo(Instant.parse("2026-10-29T04:00:00Z"));
  assertThat(ChartRefreshSchedule.next(Instant.parse("2026-10-29T04:00:00Z"))).isEqualTo(Instant.parse("2026-10-30T04:00:00Z"));
  assertThat(ChartRefreshSchedule.last(Instant.parse("2026-10-29T03:59:59Z"))).isEqualTo(Instant.parse("2026-10-28T04:00:00Z"));
  assertThat(ChartRefreshSchedule.last(Instant.parse("2026-10-29T04:00:00Z"))).isEqualTo(Instant.parse("2026-10-29T04:00:00Z"));
  assertThat(ChartRefreshSchedule.last(Instant.parse("2026-10-29T09:00:00Z"))).isEqualTo(Instant.parse("2026-10-29T04:00:00Z"));
  assertThat(ChartRefreshSchedule.next(Instant.parse("2026-12-31T09:00:00Z"))).isEqualTo(Instant.parse("2027-01-01T04:00:00Z"));
  var scheduled=LiveChartCollectionScheduling.class.getMethod("tick").getAnnotation(Scheduled.class);
  assertThat(scheduled.cron()).isEqualTo("0 0 13 * * *");assertThat(scheduled.zone()).isEqualTo("Asia/Seoul");
 }
 @Test void productionSchedulerWiresAndSkipsAlreadyCollectedScopes() {
  var collection=org.mockito.Mockito.mock(ChartCollection.class);var query=org.mockito.Mockito.mock(ChartQuery.class);
  org.mockito.Mockito.when(query.read(org.mockito.ArgumentMatchers.any())).thenAnswer(call ->
   new ChartQuery.Published(call.getArgument(0),ChartRefreshSchedule.last(Instant.now()).plusSeconds(1),1,false,java.util.List.of()));
  try(var context=new org.springframework.context.annotation.AnnotationConfigApplicationContext()){
   context.getEnvironment().setActiveProfiles("staging");
   context.getEnvironment().getPropertySources().addFirst(new org.springframework.core.env.MapPropertySource("chart-live",java.util.Map.of("songrecord.charts.live-enabled","true","songrecord.charts.storage-approved","true","songrecord.charts.scheduling-enabled","true")));
   context.registerBean(ChartCollection.class,()->collection);context.registerBean(ChartQuery.class,()->query);
   context.register(LiveChartCollectionScheduling.class);context.refresh();
   context.getBean(LiveChartCollectionScheduling.class).tick();
   org.mockito.Mockito.verify(query,org.mockito.Mockito.times(6)).read(org.mockito.ArgumentMatchers.any());
   org.mockito.Mockito.verifyNoInteractions(collection);
   org.mockito.Mockito.when(query.read(org.mockito.ArgumentMatchers.any())).thenThrow(new com.ksh321.songrecord.api.web.ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"CHART_SOURCE_UNAVAILABLE","fixture",true,java.util.Map.of()));
   context.getBean(LiveChartCollectionScheduling.class).tick();
   org.mockito.Mockito.verify(collection,org.mockito.Mockito.times(6)).run(org.mockito.ArgumentMatchers.any());
  }
 }

}
