package com.focuslock;

import android.app.AlarmManager;
import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.lang.reflect.Method;

import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class BlockerServiceTest {

    private BlockerService service;
    private AlarmManager mockAlarmManager;

    @Before
    public void setUp() {
        // Mock the service but allow real methods to run
        service = mock(BlockerService.class, CALLS_REAL_METHODS);
        mockAlarmManager = mock(AlarmManager.class);

        // Whenever the service asks for the ALARM_SERVICE, give it our mock
        when(service.getSystemService(Context.ALARM_SERVICE)).thenReturn(mockAlarmManager);
    }

    @Test
    public void testScheduleDailyReset_SchedulesAlarmInTheFuture() throws Exception {
        // 1. Use Reflection to access the private scheduling method
        Method scheduleMethod = BlockerService.class.getDeclaredMethod("scheduleDailyReset");
        scheduleMethod.setAccessible(true);

        // 2. Run the method
        scheduleMethod.invoke(service);

        // 3. Capture the time argument passed into AlarmManager.setRepeating
        ArgumentCaptor<Long> timeCaptor = ArgumentCaptor.forClass(Long.class);

        verify(mockAlarmManager).setRepeating(
                eq(AlarmManager.RTC_WAKEUP),
                timeCaptor.capture(), // Capture the exact millisecond timestamp
                eq(AlarmManager.INTERVAL_DAY),
                any() // We don't care about the PendingIntent for this test
        );

        // 4. Assert the logic calculates a valid future time
        long scheduledTime = timeCaptor.getValue();
        long currentTime = System.currentTimeMillis();

        // The alarm must be scheduled for the future, never the past
        assertTrue("Alarm should be scheduled in the future", scheduledTime > currentTime);
    }
}