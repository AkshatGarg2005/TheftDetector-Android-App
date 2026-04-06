package com.example.theftdetector;

import android.content.Context;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometer;
    
    private TextView tvStatus;
    private Button btnToggleState;
    
    private boolean isArmed = false;
    private boolean isAlarmPlaying = false;
    
    private MediaPlayer alarmPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        btnToggleState = findViewById(R.id.btnToggleState);

        // Initialize the SensorManager and Accelerometer
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }

        // Set up the alarm audio
        Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (alarmUri == null) {
            // Fallback to ringtone if alarm is not available
            alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        }
        
        alarmPlayer = MediaPlayer.create(this, alarmUri);
        if (alarmPlayer != null) {
            alarmPlayer.setLooping(true);
        }

        // Handle button clicks to toggle Armed/Disarmed state
        btnToggleState.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isArmed) {
                    disarmSystem();
                } else {
                    armSystem();
                }
            }
        });
    }

    private void armSystem() {
        isArmed = true;
        tvStatus.setText("Status: ARMED");
        tvStatus.setTextColor(Color.RED);
        btnToggleState.setText("DISARM SYSTEM");
        btnToggleState.setBackgroundColor(Color.parseColor("#4CAF50")); // Green background when armed to prompt disarm
    }

    private void disarmSystem() {
        isArmed = false;
        isAlarmPlaying = false;
        
        // Stop the media player if it is playing
        if (alarmPlayer != null && alarmPlayer.isPlaying()) {
            alarmPlayer.pause();
            alarmPlayer.seekTo(0);
        }
        
        tvStatus.setText("Status: Disarmed");
        tvStatus.setTextColor(Color.parseColor("#4CAF50"));
        btnToggleState.setText("ARM SYSTEM");
        btnToggleState.setBackgroundColor(Color.parseColor("#F44336")); // Red background when disarmed to prompt arm
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Register sensor listener when the activity comes to the foreground
        if (sensorManager != null && accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Unregister sensor listener when the activity is not in the foreground to save battery
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];

            // Calculate the total acceleration magnitude
            // Math.sqrt(x^2 + y^2 + z^2) gives the combined force in all directions.
            // Since gravity is ~9.8 m/s^2, a value significantly higher (like 12.0f) 
            // indicates that the device has been moved or picked up.
            double magnitude = Math.sqrt((x * x) + (y * y) + (z * z));

            if (isArmed && !isAlarmPlaying && magnitude > 12.0f) {
                triggerAlarm();
            }
        }
    }

    private void triggerAlarm() {
        isAlarmPlaying = true;
        tvStatus.setText("Status: THEFT DETECTED!");
        
        if (alarmPlayer != null && !alarmPlayer.isPlaying()) {
            alarmPlayer.start();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not needed for this implementation
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up the media player resources
        if (alarmPlayer != null) {
            if (alarmPlayer.isPlaying()) {
                alarmPlayer.stop();
            }
            alarmPlayer.release();
            alarmPlayer = null;
        }
    }
}