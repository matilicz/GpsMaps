package com.example.gpsmaps;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.widget.Toolbar;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.OutputStream;

public class MainActivity extends AppCompatActivity implements LocationListener {
   private static final String TAG = "GPSA";
   private static final int MY_PERMISSION_ACCESS_FINE_LOCATION = 1;
   private static final int MY_PERMISSION_ACCESS_COARSE_LOCATION = 2;

   private SwipeRefreshLayout swipeRefreshLayout;
   private TextView text_network, text_gps, bestprovider, longitude, latitude, archivaldata;
   private LocationManager locationManager;
   private Criteria criteria;
   private Location location;
   private String bp;
   private MapView osm;
   private MapController mapController;
   private EditText phoneInput;

   @Override
   public boolean onCreateOptionsMenu(Menu menu) {
      getMenuInflater().inflate(R.menu.menu, menu);
      return true;
   }

   @Override
   public boolean onOptionsItemSelected(@NonNull MenuItem item) {
      int id = item.getItemId();
      if (id == R.id.sms) {
         sendCoordsViaSms();
         return true;
      } else if (id == R.id.save) {
         saveMapAsImage();
         return true;
      } else if (id == R.id.share) {
         shareCoordinates();
         return true;
      } else if (id == R.id.weather) {

          if (location == null) {
              Toast.makeText(this, "Brak lokalizacji!", Toast.LENGTH_SHORT).show();
              return true;
          }

          Intent intent = new Intent(this, WeatherActivity.class);
          intent.putExtra("lat", location.getLatitude());
          intent.putExtra("lon", location.getLongitude());
          startActivity(intent);

          return true;
      } else {
         return super.onOptionsItemSelected(item);
      }
   }

   @Override
   protected void onCreate(Bundle savedInstanceState) {
      super.onCreate(savedInstanceState);
      setContentView(R.layout.activity_main);

      phoneInput = findViewById(R.id.phone_input);
      swipeRefreshLayout = findViewById(R.id.main);
      text_network = findViewById(R.id.text_network);
      text_gps = findViewById(R.id.text_gps);
      bestprovider = findViewById(R.id.bestprovider);
      longitude = findViewById(R.id.longitude);
      latitude = findViewById(R.id.latitude);
      archivaldata = findViewById(R.id.archival_data);
      osm = findViewById(R.id.osm);
      Toolbar toolbar = findViewById(R.id.toolbar);
      setSupportActionBar(toolbar);

      Context context = getApplicationContext();
      Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context));
      osm.setTileSource(TileSourceFactory.MAPNIK);
      osm.setBuiltInZoomControls(true);
      osm.setMultiTouchControls(true);
      mapController = (MapController) osm.getController();
      mapController.setZoom(12);

      GeoPoint geoPoint = new GeoPoint(0.0, 0.0);
      mapController.setCenter(geoPoint);
      mapController.animateTo(geoPoint);
      addMarkerToMap(geoPoint);

      criteria = new Criteria();
      locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
      bp = locationManager.getBestProvider(criteria, true);

      if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
         ActivityCompat.requestPermissions(this, new String[]{
                     Manifest.permission.ACCESS_FINE_LOCATION,
                     Manifest.permission.ACCESS_COARSE_LOCATION},
               MY_PERMISSION_ACCESS_FINE_LOCATION);
         return;
      }

      location = locationManager.getLastKnownLocation(bp);

      locationManager.requestLocationUpdates(
            "" + bp,
            500,
            0.5f,
            this
      );

      bestprovider.setText("Best provider: " + bp);
      if (location != null) {
         longitude.setText("Longitude: " + location.getLongitude());
         latitude.setText("Latitude: " + location.getLatitude());
      } else {
         longitude.setText("Longitude: N/A");
         latitude.setText("Latitude: N/A");
      }
      archivaldata.setText("Measurement reading:\n\n");
      Log.d(TAG, bp + " " + (location != null ? location.getLongitude() : "N/A") + " " + (location != null ? location.getLatitude() : "N/A"));

      swipeRefreshLayout.setOnRefreshListener(() -> {
         swipeRefreshLayout.setRefreshing(false);
         boolean connection = isNetworkAvaiable();
         if (connection) {
            text_network.setText("internet connect");
            text_network.setTextColor(Color.GREEN);
         } else {
            text_network.setText("no internet");
            text_network.setTextColor(Color.RED);
         }
         text_gps.setText("GPS ON");
         text_gps.setTextColor(Color.GREEN);
      });
      swipeRefreshLayout.setColorSchemeColors(Color.YELLOW);

      ActivityCompat.requestPermissions(this, new String[]{ Manifest.permission.SEND_SMS }, 100);
   }

   private boolean isNetworkAvaiable() {
      return true;
   }

   @Override
   public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
      super.onRequestPermissionsResult(requestCode, permissions, grantResults);
      switch (requestCode) {
         case MY_PERMISSION_ACCESS_FINE_LOCATION: {
            if (permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_FINE_LOCATION)
                  && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
               Log.d(TAG, "Permission ACCESS_FINE_LOCATION was granted");
               Toast.makeText(this, "Permission ACCESS_FINE_LOCATION was granted", Toast.LENGTH_SHORT).show();
               this.recreate();
            } else {
               Log.d(TAG, "Permission ACCESS_FINE_LOCATION denied");
               Toast.makeText(this, "Permission ACCESS_FINE_LOCATION denied", Toast.LENGTH_SHORT).show();
            }
            break;
         }
         case MY_PERMISSION_ACCESS_COARSE_LOCATION: {
            if (permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_COARSE_LOCATION)
                  && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
               Log.d(TAG, "Permission ACCESS_COARSE_LOCATION was granted");
               Toast.makeText(this, "Permission ACCESS_COARSE_LOCATION was granted", Toast.LENGTH_SHORT).show();
               this.recreate();
            } else {
               Log.d(TAG, "Permission ACCESS_COARSE_LOCATION denied");
               Toast.makeText(this, "Permission ACCESS_COARSE_LOCATION denied", Toast.LENGTH_SHORT).show();
            }
            break;
         }
         default:
            Log.d(TAG, "Another permissions");
      }
   }

   @Override
   public void onLocationChanged(@NonNull Location location) {
      bp = locationManager.getBestProvider(criteria, true);
      bestprovider.setText("Best provider: " + bp);
      longitude.setText("Longitude: " + location.getLongitude());
      latitude.setText("Latitude: " + location.getLatitude());
      archivaldata.setText(archivaldata.getText() + " " + location.getLongitude() + "   :   " + location.getLatitude() + "\n");

      if (osm != null && location != null) {
         mapController.setCenter(new GeoPoint(location.getLatitude(), location.getLongitude()));
         addMarkerToMap(new GeoPoint(location.getLatitude(), location.getLongitude()));
      }
      Log.d(TAG, "Location: " + bp + " " + location.getLongitude() + " " + location.getLatitude());
   }

   public void addMarkerToMap(GeoPoint center) {
      Marker marker = new Marker(osm);
      marker.setPosition(center);
      marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
      marker.setIcon(getResources().getDrawable(R.drawable.gps));
      osm.getOverlays().clear();
      osm.getOverlays().add(marker);
      osm.invalidate();
      marker.setTitle("My position");
   }

   private void sendCoordsViaSms() {
      String phoneNumber = phoneInput.getText().toString().trim();

      if (phoneNumber.isEmpty()) {
         Toast.makeText(this, "Wpisz numer telefonu!", Toast.LENGTH_SHORT).show();
         return;
      }

      if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
              != PackageManager.PERMISSION_GRANTED) {
         Toast.makeText(this, "Brak uprawnień do wysyłania SMS!", Toast.LENGTH_SHORT).show();
         return;
      }

      if (location == null) {
         Toast.makeText(this, "Brak aktualnej lokalizacji!", Toast.LENGTH_SHORT).show();
         return;
      }

      double lat = location.getLatitude();
      double lon = location.getLongitude();

      String message = "Moje koordynaty:\nLat: " + lat + "\nLon: " + lon +
              "\nhttps://maps.google.com/?q=" + lat + "," + lon;

      try {
         android.telephony.SmsManager smsManager = android.telephony.SmsManager.getDefault();
         smsManager.sendTextMessage(phoneNumber, null, message, null, null);

         Toast.makeText(this, "SMS wysłany!", Toast.LENGTH_SHORT).show();

      } catch (Exception e) {
         Toast.makeText(this, "Błąd przy wysyłaniu SMS!", Toast.LENGTH_SHORT).show();
      }
   }

   private void shareCoordinates() {

      if (location == null) {
         Toast.makeText(this, "Brak aktualnej lokalizacji!", Toast.LENGTH_SHORT).show();
         return;
      }

      double lat = location.getLatitude();
      double lon = location.getLongitude();

      String message = "Moja lokalizacja:\nLat: " + lat + "\nLon: " + lon +
              "\nhttps://maps.google.com/?q=" + lat + "," + lon;

      Intent shareIntent = new Intent(Intent.ACTION_SEND);
      shareIntent.setType("text/plain");
      shareIntent.putExtra(Intent.EXTRA_TEXT, message);

      startActivity(Intent.createChooser(shareIntent, "Udostępnij koordynaty przez:"));
   }

   private void saveMapAsImage() {
      if (osm == null) {
         Toast.makeText(this, "Mapa jest niedostępna!", Toast.LENGTH_SHORT).show();
         return;
      }
      osm.setDrawingCacheEnabled(true);
      Bitmap bitmap = Bitmap.createBitmap(osm.getDrawingCache());
      osm.setDrawingCacheEnabled(false);

      if (bitmap == null) {
         Toast.makeText(this, "Błąd tworzenia zdjęcia mapy!", Toast.LENGTH_SHORT).show();
         return;
      }
      ContentValues values = new ContentValues();
      values.put(MediaStore.Images.Media.DISPLAY_NAME, "map_" + System.currentTimeMillis() + ".png");
      values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
      values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/GPSMaps");  // folder
      values.put(MediaStore.Images.Media.IS_PENDING, 1);

      ContentResolver resolver = getContentResolver();
      Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

      try {
         OutputStream out = resolver.openOutputStream(uri);
         bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
         out.close();

         values.put(MediaStore.Images.Media.IS_PENDING, 0);
         resolver.update(uri, values, null, null);

         Toast.makeText(this, "Zapisano zdjęcie do: Pictures/GPSMaps", Toast.LENGTH_LONG).show();

      } catch (Exception e) {
         Toast.makeText(this, "Błąd zapisu zdjęcia!", Toast.LENGTH_SHORT).show();
         e.printStackTrace();
      }
   }



}
