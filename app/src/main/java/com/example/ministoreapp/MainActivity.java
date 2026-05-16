package com.example.ministoreapp;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.ministoreapp.database.AppDatabase;
import com.example.ministoreapp.model.Product;
import com.example.ministoreapp.model.User;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnSuccessListener;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ProductAdapter adapter;
    private EditText searchEditText;
    private CardView bannerContainer;
    private ViewPager2 bannerViewPager;
    private TextView tvLocation, tvSectionTitle;
    private FusedLocationProviderClient fusedLocationClient;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private Handler sliderHandler = new Handler(Looper.getMainLooper());
    private List<Product> allProducts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 1. Check Login Session
        SharedPreferences pref = getSharedPreferences("user_prefs", MODE_PRIVATE);
        boolean isLoggedIn = pref.getBoolean("isLoggedIn", false);
        if (!isLoggedIn) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        searchEditText = findViewById(R.id.searchEditText);
        recyclerView = findViewById(R.id.recyclerView);
        bannerContainer = findViewById(R.id.bannerContainer);
        bannerViewPager = findViewById(R.id.bannerViewPager);
        tvLocation = findViewById(R.id.tvLocation);
        tvSectionTitle = findViewById(R.id.tvSectionTitle);
        LinearLayout locationContainer = findViewById(R.id.locationContainer);
        ImageView ivCart = findViewById(R.id.ivCart);
        ImageView ivUserLogo = findViewById(R.id.ivUserLogo);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        locationContainer.setOnClickListener(v -> showLocationBottomSheet());

        // Setup Banner
        List<String> bannerUrls = Arrays.asList(
            "https://rukminim1.flixcart.com/fk-p-flap/1600/270/image/8a89ee09acc1a9e5.jpg",
            "https://rukminim1.flixcart.com/fk-p-flap/1600/270/image/9384b37a848c5e60.jpg",
            "https://rukminim1.flixcart.com/fk-p-flap/1600/270/image/3110091876f80993.jpg"
        );
        BannerAdapter bannerAdapter = new BannerAdapter(bannerUrls);
        bannerViewPager.setAdapter(bannerAdapter);

        // Auto-scroll logic (4 seconds)
        bannerViewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                sliderHandler.removeCallbacks(sliderRunnable);
                sliderHandler.postDelayed(sliderRunnable, 4000); // 4 seconds
            }
        });

        ivCart.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, CartActivity.class)));
        ivUserLogo.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ProfileActivity.class)));
        
        // Load user profile image if exists
        String userIdentifier = pref.getString("userIdentifier", "");
        AppDatabase db = AppDatabase.getInstance(this);
        new Thread(() -> {
            User user = db.userDao().getUserByEmail(userIdentifier);
            if (user == null) {
                user = db.userDao().getUserByPhone(userIdentifier);
            }
            if (user != null && user.getProfileImage() != null) {
                String imagePath = user.getProfileImage();
                runOnUiThread(() -> {
                    com.bumptech.glide.Glide.with(this)
                            .load(imagePath)
                            .circleCrop()
                            .into(ivUserLogo);
                });
            }
        }).start();

        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));

        allProducts = getDummyProducts();
        adapter = new ProductAdapter(new ArrayList<>(allProducts));
        recyclerView.setAdapter(adapter);

        // Setup Category Click Listeners
        setupCategoryListeners();

        // Automatically set location on start
        checkLocationPermission();

        // Enhanced fade-in for the banner
        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
        bannerContainer.startAnimation(fadeIn);

        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupCategoryListeners() {
        LinearLayout categoryLayout = findViewById(R.id.categoryLayout);
        // The categories are inside the first child of categoryLayout because of <include>
        if (categoryLayout.getChildCount() > 0 && categoryLayout.getChildAt(0) instanceof LinearLayout) {
            LinearLayout container = (LinearLayout) categoryLayout.getChildAt(0);
            for (int i = 0; i < container.getChildCount(); i++) {
                View categoryView = container.getChildAt(i);
                if (categoryView instanceof LinearLayout) {
                    final int index = i;
                    categoryView.setOnClickListener(v -> {
                        String category = "";
                        switch (index) {
                            case 0: category = "For You"; break;
                            case 1: category = "Fashion"; break;
                            case 2: category = "Mobiles"; break;
                            case 3: category = "Beauty"; break;
                            case 4: category = "Electronics"; break;
                            case 5: category = "Home"; break;
                            case 6: category = "Appliances"; break;
                            case 7: category = "Toys"; break;
                            case 8: category = "Food"; break;
                            case 9: category = "Auto"; break;
                            case 10: category = "Sports"; break;
                        }
                        filterByCategory(category);
                        updateCategorySelection(index);
                    });
                }
            }
        }
    }

    private void filterByCategory(String category) {
        if (category.equals("For You")) {
            adapter = new ProductAdapter(new ArrayList<>(allProducts));
            tvSectionTitle.setText("Deals of the Day");
        } else {
            List<Product> filteredList = new ArrayList<>();
            for (Product p : allProducts) {
                if (p.getCategory().equalsIgnoreCase(category)) {
                    filteredList.add(p);
                }
            }
            adapter = new ProductAdapter(filteredList);
            tvSectionTitle.setText(category + " Products");
        }
        recyclerView.setAdapter(adapter);
    }

    private void updateCategorySelection(int selectedIndex) {
        LinearLayout categoryLayout = findViewById(R.id.categoryLayout);
        if (categoryLayout.getChildCount() == 0 || !(categoryLayout.getChildAt(0) instanceof LinearLayout)) {
            return;
        }

        LinearLayout container = (LinearLayout) categoryLayout.getChildAt(0);
        int primaryColor = ContextCompat.getColor(this, R.color.colorPrimary);
        int blackColor = ContextCompat.getColor(this, R.color.text_black);

        for (int i = 0; i < container.getChildCount(); i++) {
            View v = container.getChildAt(i);
            if (v instanceof LinearLayout) {
                LinearLayout item = (LinearLayout) v;
                ImageView iv = (ImageView) item.getChildAt(0);
                TextView tv = (TextView) item.getChildAt(1);

                if (i == selectedIndex) {
                    tv.setTextColor(primaryColor);
                    tv.setTypeface(null, android.graphics.Typeface.BOLD);
                    iv.setColorFilter(primaryColor);
                } else {
                    tv.setTextColor(blackColor);
                    tv.setTypeface(null, android.graphics.Typeface.NORMAL);
                    iv.clearColorFilter();
                }
            }
        }
    }

    private void showLocationBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.layout_location_bottom_sheet, null);
        bottomSheetDialog.setContentView(view);

        EditText etSearchLocation = view.findViewById(R.id.etSearchLocation);
        RecyclerView rvSuggestions = view.findViewById(R.id.rvLocationSuggestions);
        rvSuggestions.setLayoutManager(new LinearLayoutManager(this));

        etSearchLocation.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 2) {
                    searchLocation(s.toString(), rvSuggestions, bottomSheetDialog);
                } else {
                    rvSuggestions.setVisibility(View.GONE);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        view.findViewById(R.id.ivClose).setOnClickListener(v -> bottomSheetDialog.dismiss());
        view.findViewById(R.id.llCurrentLocation).setOnClickListener(v -> {
            checkLocationPermission();
            bottomSheetDialog.dismiss();
        });
        view.findViewById(R.id.tvAddNew).setOnClickListener(v -> {
            Toast.makeText(this, "Add New Address clicked", Toast.LENGTH_SHORT).show();
        });

        bottomSheetDialog.show();
    }

    private void searchLocation(String query, RecyclerView rv, BottomSheetDialog dialog) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        new Thread(() -> {
            try {
                List<Address> addresses = geocoder.getFromLocationName(query, 5);
                runOnUiThread(() -> {
                    if (addresses != null && !addresses.isEmpty()) {
                        rv.setVisibility(View.VISIBLE);
                        rv.setAdapter(new LocationSuggestionAdapter(addresses, address -> {
                            String city = address.getLocality();
                            String adminArea = address.getAdminArea();
                            String locationText = (city != null ? city : "") + (city != null && adminArea != null ? ", " : "") + (adminArea != null ? adminArea : "");
                            if (locationText.isEmpty()) locationText = address.getAddressLine(0);
                            tvLocation.setText(locationText);
                            dialog.dismiss();
                        }));
                    } else {
                        rv.setVisibility(View.GONE);
                    }
                });
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private static class LocationSuggestionAdapter extends RecyclerView.Adapter<LocationSuggestionAdapter.ViewHolder> {
        private List<Address> addresses;
        private OnAddressClickListener listener;

        interface OnAddressClickListener {
            void onAddressClick(Address address);
        }

        LocationSuggestionAdapter(List<Address> addresses, OnAddressClickListener listener) {
            this.addresses = addresses;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_location_suggestion, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Address address = addresses.get(position);
            String fullAddress = address.getAddressLine(0);
            holder.tvSuggestion.setText(fullAddress);
            holder.itemView.setOnClickListener(v -> listener.onAddressClick(address));
        }

        @Override
        public int getItemCount() {
            return addresses.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvSuggestion;
            ViewHolder(View itemView) {
                super(itemView);
                tvSuggestion = itemView.findViewById(R.id.tvSuggestion);
            }
        }
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            getLastLocation();
        }
    }

    private void getLastLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(Location location) {
                        if (location != null) {
                            updateLocationUI(location);
                        } else {
                            Toast.makeText(MainActivity.this, "Unable to get location", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void updateLocationUI(Location location) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                String city = address.getLocality();
                String postalCode = address.getPostalCode();
                String locationText = city + (postalCode != null ? " - " + postalCode : "");
                tvLocation.setText(locationText);
            }
        } catch (IOException e) {
            e.printStackTrace();
            tvLocation.setText(location.getLatitude() + ", " + location.getLongitude());
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getLastLocation();
            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private Runnable sliderRunnable = new Runnable() {
        @Override
        public void run() {
            int nextItem = bannerViewPager.getCurrentItem() + 1;
            if (bannerViewPager.getAdapter() != null && nextItem >= bannerViewPager.getAdapter().getItemCount()) {
                nextItem = 0;
            }
            bannerViewPager.setCurrentItem(nextItem, true);
        }
    };

    @Override
    protected void onPause() {
        super.onPause();
        sliderHandler.removeCallbacks(sliderRunnable);
    }

    @Override
    protected void onResume() {
        super.onResume();
        sliderHandler.postDelayed(sliderRunnable, 4000);
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    getSharedPreferences("user_prefs", MODE_PRIVATE).edit().clear().apply();
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    finish();
                })
                .setNegativeButton("No", null)
                .show();
    }

    private List<Product> getDummyProducts() {
        List<Product> list = new ArrayList<>();
        list.add(new Product("1", "Premium Wireless Headphones", "Noise cancelling headphones", 4999.0, 9999.0, "50% off", 4.5f, "https://m.media-amazon.com/images/I/61+9X7V+fML._AC_UY218_.jpg", "Electronics"));
        list.add(new Product("2", "Smart Fitness Band", "Waterproof fitness tracker", 1999.0, 3999.0, "50% off", 4.2f, "https://m.media-amazon.com/images/I/71Xm8+6Ym9L._AC_UY218_.jpg", "Electronics"));
        list.add(new Product("3", "Running Shoes Pro", "Comfortable for long runs", 2499.0, 4999.0, "50% off", 4.0f, "https://m.media-amazon.com/images/I/61u9zN1NstL._AC_UL320_.jpg", "Fashion"));
        list.add(new Product("4", "Ultra Slim Laptop", "15 inch display, 8GB RAM", 45990.0, 55000.0, "16% off", 4.8f, "https://m.media-amazon.com/images/I/61Qe0euJJZL._AC_UY218_.jpg", "Electronics"));
        list.add(new Product("5", "Digital SLR Camera", "24.2 MP, CMOS sensor", 32990.0, 40000.0, "17% off", 4.6f, "https://m.media-amazon.com/images/I/718M2f036xL._AC_UY218_.jpg", "Electronics"));
        list.add(new Product("6", "Smart Home Speaker", "Voice controlled speaker", 3499.0, 5999.0, "41% off", 4.3f, "https://m.media-amazon.com/images/I/61MBt852m8L._AC_UY218_.jpg", "Electronics"));
        list.add(new Product("7", "Gaming Keyboard RGB", "Mechanical keys with RGB lighting", 2999.0, 4999.0, "40% off", 4.4f, "https://m.media-amazon.com/images/I/61p-LAnm92L._AC_UY218_.jpg", "Electronics"));
        list.add(new Product("8", "Leather Laptop Bag", "Genuine leather, fits 15 inch", 1599.0, 2999.0, "46% off", 4.1f, "https://m.media-amazon.com/images/I/81P7iU5X36L._AC_UY218_.jpg", "Fashion"));
        list.add(new Product("9", "Stainless Steel Water Bottle", "Insulated, keeps cold for 24h", 899.0, 1499.0, "40% off", 4.7f, "https://m.media-amazon.com/images/I/61HAtRj7D1L._AC_UL320_.jpg", "Home"));
        list.add(new Product("10", "Wireless Gaming Mouse", "High precision sensor, ergonomic", 1299.0, 2499.0, "48% off", 4.3f, "https://m.media-amazon.com/images/I/61NfNqX1-RL._AC_UY218_.jpg", "Electronics"));
        list.add(new Product("11", "Cotton Polo T-Shirt", "100% Cotton, regular fit", 799.0, 1299.0, "38% off", 4.2f, "https://m.media-amazon.com/images/I/71cvoS3UeJL._AC_UL320_.jpg", "Fashion"));
        list.add(new Product("12", "Polarized Sunglasses", "UV protection, classic aviator", 1499.0, 2999.0, "50% off", 4.5f, "https://m.media-amazon.com/images/I/51p8Uu6G6AL._AC_UL320_.jpg", "Fashion"));
        list.add(new Product("13", "Smart Watch Series 7", "AMOLED Display, Blood Oxygen Monitor", 24999.0, 35000.0, "28% off", 4.7f, "https://m.media-amazon.com/images/I/71Lfnk5mS4L._AC_UY218_.jpg", "Electronics"));
        list.add(new Product("14", "Portable Bluetooth Speaker", "Powerful bass, 20h playtime", 3999.0, 7999.0, "50% off", 4.4f, "https://m.media-amazon.com/images/I/71yG+yN+UWL._AC_UY218_.jpg", "Electronics"));
        list.add(new Product("15", "Active Noise Cancelling Earbuds", "True wireless, sweat resistant", 5999.0, 11999.0, "50% off", 4.6f, "https://m.media-amazon.com/images/I/61S9aVnRZDL._AC_UY218_.jpg", "Electronics"));
        
        // Adding items for new categories
        list.add(new Product("16", "Automatic Washing Machine", "7kg Front Load, Inverter", 28000.0, 35000.0, "20% off", 4.4f, "https://m.media-amazon.com/images/I/71D9O7K9O+L._AC_UY218_.jpg", "Appliances"));
        list.add(new Product("17", "Double Door Refrigerator", "260L, Frost Free", 22000.0, 28000.0, "21% off", 4.3f, "https://m.media-amazon.com/images/I/71D9O7K9O+L._AC_UY218_.jpg", "Appliances"));
        list.add(new Product("18", "Soft Plush Teddy Bear", "Large size, soft brown", 899.0, 1500.0, "40% off", 4.6f, "https://m.media-amazon.com/images/I/61p-LAnm92L._AC_UY218_.jpg", "Toys"));
        list.add(new Product("19", "Instant Noodles Pack", "Masala flavor, pack of 12", 180.0, 210.0, "14% off", 4.5f, "https://m.media-amazon.com/images/I/71Lfnk5mS4L._AC_UY218_.jpg", "Food"));
        list.add(new Product("20", "Cricket Bat Willow", "Grade 1 English Willow", 5999.0, 8999.0, "33% off", 4.8f, "https://m.media-amazon.com/images/I/61u9zN1NstL._AC_UL320_.jpg", "Sports"));
        list.add(new Product("21", "Car Phone Holder", "Dashboard mount, 360 degree", 499.0, 999.0, "50% off", 4.1f, "https://m.media-amazon.com/images/I/61p-LAnm92L._AC_UY218_.jpg", "Auto"));
        list.add(new Product("22", "Flagship Smartphone", "12GB RAM, 256GB Storage", 54999.0, 69999.0, "21% off", 4.9f, "https://m.media-amazon.com/images/I/71Xm8+6Ym9L._AC_UY218_.jpg", "Mobiles"));
        list.add(new Product("23", "Budget 5G Phone", "6GB RAM, 128GB Storage", 12999.0, 18999.0, "31% off", 4.2f, "https://m.media-amazon.com/images/I/71Xm8+6Ym9L._AC_UY218_.jpg", "Mobiles"));
        list.add(new Product("24", "Luxury Face Serum", "Anti-aging formula, 30ml", 1299.0, 1999.0, "35% off", 4.7f, "https://m.media-amazon.com/images/I/61HAtRj7D1L._AC_UL320_.jpg", "Beauty"));
        list.add(new Product("25", "Matte Lipstick Set", "Long lasting, set of 4", 899.0, 1499.0, "40% off", 4.4f, "https://m.media-amazon.com/images/I/51p8Uu6G6AL._AC_UL320_.jpg", "Beauty"));

        return list;
    }
}