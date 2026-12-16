package org.inaturalist.android;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;

import androidx.databinding.DataBindingUtil;
import androidx.databinding.ViewDataBinding;
import androidx.fragment.app.DialogFragment;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.util.Pair;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.DatePicker;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;

import com.evernote.android.state.State;
import com.livefront.bridge.Bridge;
import com.squareup.picasso.Picasso;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.tinylog.Logger;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

public class ExploreFiltersActivity extends AppCompatActivity {
    public static final String SEARCH_FILTERS = "search_filters";
    public static final String ALL_ANNOTATIONS = "all_annotations";

    private static final String[] ICONIC_TAXA = {
            "Plantae", "Aves", "Insecta", "Amphibia", "Reptilia", "Fungi", "Animalia", "Chromista", "Protozoa", "Actinopterygii", "Mammalia", "Mollusca", "Arachnida", "Unknown"
    };

    private static final int REQUEST_CODE_SEARCH_PROJECTS = 0x1000;
    private static final int REQUEST_CODE_SEARCH_USERS = 0x1001;
    private static final int REQUEST_CODE_SEARCH_WITHOUT_IDENT_USERS = 0x1002;
    private static final int REQUEST_CODE_SEARCH_IDENT_USERS = 0x1003;
    private static final String TAG = "ExploreFiltersActivity";

    private INaturalistApp mApp;
    private ActivityHelper mHelper;

    @State public ExploreSearchFilters mSearchFilters;

    private Handler mHandler;

    private RecyclerView mTaxonicIcons;
    private Button mApplyFilters;
    private CheckBox mShowMyObservationsCheckbox;
    private CheckBox mHideMyObservationsCheckbox;
    private ViewGroup mShowMyObservationsRow;
    private ViewGroup mHideMyObservationsRow;
    private ImageView mProjectPic;
    private TextView mProjectName;
    private ImageView mClearProject;
    private ImageView mUserPic;
    private TextView mUserName;
    private ImageView mClearUser;
    private ImageView mWithoutIdentUserPic;
    private TextView mWithoutIdentUserName;
    private ImageView mClearWithoutIdentUser;
    private android.widget.LinearLayout mIdentTaxaContainer;
    private View mAddIdentTaxon;
    private android.widget.LinearLayout mIdentTaxaExclusiveContainer;
    private View mAddIdentTaxonExclusive;
    private final Set<String> mResolvedTaxa = new HashSet<>(); // Taxon IDs whose name we already tried to look up
    private Spinner mGeoprivacy;
    private ImageView mIdentUserPic;
    private TextView mIdentUserName;
    private ImageView mClearIdentUser;
    private android.widget.LinearLayout mWithoutTaxaContainer;
    private View mAddWithoutTaxon;
    private Spinner mHighestRank;
    private Spinner mLowestRank;
    private Spinner mTaxonGeoprivacy;
    private EditText mFiltersUrl;
    private View mCopyFiltersUrl;
    private EditText mMaxAccuracy;
    private Spinner mOauthApplicationId;
    private boolean mUpdatingFields = false; // True while we programmatically set the text of the fields above
    private long mLastUrlEditTime = 0; // When the user last typed in the URL box
    private CheckBox mResearchGradeCheckbox;
    private View mResearchGradeContainer;
    private CheckBox mNeedsIdCheckbox;
    private View mNeedsIdContainer;
    private CheckBox mCasualGradeCheckbox;
    private View mCasualGradeContainer;
    private CheckBox mHasPhotosCheckbox;
    private View mHasPhotos;
    private CheckBox mHasSoundsCheckbox;
    private View mHasSounds;
    private RadioButton mOptionDateAny;
    private RadioButton mOptionDateExact;
    private Spinner mDateExact;
    private RadioButton mOptionDateMinMax;
    private RadioButton mOptionDateMonths;
    private TextView mDateAny;
    private Spinner mDateMin;
    private Spinner mDateMax;
    private Spinner mDateMonths;
    private Spinner mAnnotationName;
    private TextView mAnnotationEqual;
    private Spinner mAnnotationValue;

    private MenuItem mResetFilters;
    @State public SerializableJSONArray mAllAnnotations;
    private Spinner mSortByProperty;
    private Spinner mSortByOrder;
    private TextView mShowMyObservationsLabel;
    private TextView mHideMyObservationsLabel;
    private TextView mResearchGradeLabel;
    private TextView mNeedsIdLabel;
    private TextView mCasualGradeLabel;
    private TextView mHasPhotosLabel;
    private TextView mHasSoundsLabel;


    @Override
	protected void onStop()
	{
		super.onStop();		
	}


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();

        inflater.inflate(R.menu.explore_filters_menu, menu);
        mResetFilters = menu.findItem(R.id.reset_filters);
        refreshResetFiltersButton();

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                setResult(RESULT_CANCELED);
                finish();
                return true;

            case R.id.reset_filters:
                resetFilters();
                return true;

        }
        return super.onOptionsItemSelected(item);
    }


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bridge.restoreInstanceState(this, savedInstanceState);

        ActionBar actionBar = getSupportActionBar();
        actionBar.setElevation(0);
        actionBar.setLogo(R.drawable.ic_arrow_back);
        actionBar.setHomeButtonEnabled(true);
        actionBar.setDisplayHomeAsUpEnabled(true);
        actionBar.setTitle(R.string.filters);

        mHelper = new ActivityHelper(this);
        mApp = (INaturalistApp) getApplicationContext();
        mApp.applyLocaleSettings(getBaseContext());

        ViewDataBinding binding = DataBindingUtil.inflate(getLayoutInflater(), R.layout.explore_filters, null, false);
        setContentView(binding.getRoot());

        Intent intent = getIntent();

        if (savedInstanceState == null) {
            mSearchFilters = (ExploreSearchFilters) intent.getSerializableExtra(SEARCH_FILTERS);
            mAllAnnotations = (SerializableJSONArray) intent.getSerializableExtra(ALL_ANNOTATIONS);
        }

        mHandler = new Handler();

        mApplyFilters = (Button) findViewById(R.id.apply_filters);
        mTaxonicIcons = (RecyclerView) findViewById(R.id.taxonic_icons);
        mShowMyObservationsCheckbox = findViewById(R.id.show_my_observations_checkbox);
        mShowMyObservationsRow = (ViewGroup) findViewById(R.id.show_my_observations);
        mShowMyObservationsLabel = (TextView) findViewById(R.id.show_my_observations_label);
        mHideMyObservationsCheckbox = findViewById(R.id.hide_my_observations_checkbox);
        mHideMyObservationsRow = (ViewGroup) findViewById(R.id.hide_my_observations);
        mHideMyObservationsLabel = (TextView) findViewById(R.id.hide_my_observations_label);
        mProjectPic = (ImageView) findViewById(R.id.project_pic);
        mProjectName = (TextView) findViewById(R.id.project_name);
        mClearProject = (ImageView) findViewById(R.id.clear_project);
        mUserPic = (ImageView) findViewById(R.id.user_pic);
        mUserName = (TextView) findViewById(R.id.user_name);
        mClearUser = (ImageView) findViewById(R.id.clear_user);
        mWithoutIdentUserPic = (ImageView) findViewById(R.id.without_ident_user_pic);
        mWithoutIdentUserName = (TextView) findViewById(R.id.without_ident_user_name);
        mClearWithoutIdentUser = (ImageView) findViewById(R.id.clear_without_ident_user);
        mIdentTaxaContainer = (android.widget.LinearLayout) findViewById(R.id.ident_taxa_container);
        mAddIdentTaxon = findViewById(R.id.add_ident_taxon);
        mIdentTaxaExclusiveContainer = (android.widget.LinearLayout) findViewById(R.id.ident_taxa_exclusive_container);
        mAddIdentTaxonExclusive = findViewById(R.id.add_ident_taxon_exclusive);
        mGeoprivacy = (Spinner) findViewById(R.id.geoprivacy);
        mIdentUserPic = (ImageView) findViewById(R.id.ident_user_pic);
        mIdentUserName = (TextView) findViewById(R.id.ident_user_name);
        mClearIdentUser = (ImageView) findViewById(R.id.clear_ident_user);
        mWithoutTaxaContainer = (android.widget.LinearLayout) findViewById(R.id.without_taxa_container);
        mAddWithoutTaxon = findViewById(R.id.add_without_taxon);
        mHighestRank = (Spinner) findViewById(R.id.highest_rank);
        mLowestRank = (Spinner) findViewById(R.id.lowest_rank);
        mTaxonGeoprivacy = (Spinner) findViewById(R.id.taxon_geoprivacy);
        mFiltersUrl = (EditText) findViewById(R.id.filters_url);
        mCopyFiltersUrl = findViewById(R.id.copy_filters_url);
        mMaxAccuracy = (EditText) findViewById(R.id.max_accuracy);
        mOauthApplicationId = (Spinner) findViewById(R.id.oauth_application_id);
        mResearchGradeCheckbox = findViewById(R.id.research_grade_checkbox);
        mResearchGradeContainer = (View) findViewById(R.id.research_grade);
        mResearchGradeLabel = findViewById(R.id.research_grade_label);
        mNeedsIdCheckbox = findViewById(R.id.needs_id_checkbox);
        mNeedsIdContainer = (View) findViewById(R.id.needs_id);
        mNeedsIdLabel = findViewById(R.id.needs_id_label);
        mCasualGradeCheckbox = findViewById(R.id.casual_grade_checkbox);
        mCasualGradeContainer = (View) findViewById(R.id.casual_grade);
        mCasualGradeLabel = findViewById(R.id.casual_grade_label);
        mHasPhotosCheckbox = findViewById(R.id.has_photos_checkbox);
        mHasPhotos = (View) findViewById(R.id.has_photos);
        mHasPhotosLabel = findViewById(R.id.has_photos_label);
        mHasSoundsCheckbox = findViewById(R.id.has_sounds_checkbox);
        mHasSounds = (View) findViewById(R.id.has_sounds);
        mHasSoundsLabel = findViewById(R.id.has_sounds_label);
        mOptionDateAny = (RadioButton) findViewById(R.id.option_date_any);
        mOptionDateExact = (RadioButton) findViewById(R.id.option_date_exact);
        mOptionDateMinMax = (RadioButton) findViewById(R.id.option_date_min_max);
        mOptionDateMonths = (RadioButton) findViewById(R.id.option_date_months);
        mDateAny = (TextView) findViewById(R.id.date_any);
        mDateExact = (Spinner) findViewById(R.id.date_exact);
        mDateMin = (Spinner) findViewById(R.id.date_min);
        mDateMax = (Spinner) findViewById(R.id.date_max);
        mDateMonths = (Spinner) findViewById(R.id.date_months);
        mAnnotationName = (Spinner) findViewById(R.id.annotation_name);
        mAnnotationEqual = (TextView) findViewById(R.id.annotation_equal);
        mAnnotationValue = (Spinner) findViewById(R.id.annotation_value);

        mSortByProperty = (Spinner) findViewById(R.id.sort_by_property);
        mSortByOrder = (Spinner) findViewById(R.id.sort_by_order);

        mDateAny.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mOptionDateAny.performClick();
            }
        });

        mClearUser.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mSearchFilters == null) return;

                mSearchFilters.user = null;
                refreshViewState();
            }
        });

        mUserName.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String searchUrl = INaturalistService.API_HOST + "/users/autocomplete";
                Intent intent = new Intent(ExploreFiltersActivity.this, ItemSearchActivity.class);
                intent.putExtra(ItemSearchActivity.RETURN_RESULT, true);
                intent.putExtra(ItemSearchActivity.SEARCH_HINT_TEXT, getString(R.string.search_users));
                intent.putExtra(ItemSearchActivity.SEARCH_URL, searchUrl);
                intent.putExtra(ItemSearchActivity.IS_USER, true);
                startActivityForResult(intent, REQUEST_CODE_SEARCH_USERS);
            }
        });

        // Full search URL - can be copied, or edited by hand to add params that have no dedicated filter
        mCopyFiltersUrl.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                FileUtils.copyToClipBoard(ExploreFiltersActivity.this, mFiltersUrl.getText().toString());
                Toast.makeText(ExploreFiltersActivity.this, getString(R.string.url_copied_to_clipboard), Toast.LENGTH_SHORT).show();
            }
        });

        mFiltersUrl.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                if (mUpdatingFields || (mSearchFilters == null)) return;

                // The URL is the source of truth - parse it back into the filters (anything that
                // isn't a known filter is kept as an extra param), and refresh the rest of the screen
                mLastUrlEditTime = System.currentTimeMillis();
                mSearchFilters.applyUrlQueryString(s.toString());
                refreshViewState();
            }
        });

        mMaxAccuracy.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                if (mUpdatingFields || (mSearchFilters == null)) return;

                mSearchFilters.maxPositionalAccuracy = parseIntOrNull(s.toString());
                refreshResetFiltersButton();
            }
        });

        mOauthApplicationId.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (mSearchFilters == null) return;

                String value = getResources().getStringArray(R.array.explore_oauth_app_values)[position];
                mSearchFilters.oauthApplicationId = value.isEmpty() ? null : parseIntOrNull(value);
                refreshResetFiltersButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        mClearWithoutIdentUser.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mSearchFilters == null) return;

                mSearchFilters.withoutIdentUser = null;
                refreshViewState();
            }
        });

        mWithoutIdentUserName.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String searchUrl = INaturalistService.API_HOST + "/users/autocomplete";
                Intent intent = new Intent(ExploreFiltersActivity.this, ItemSearchActivity.class);
                intent.putExtra(ItemSearchActivity.RETURN_RESULT, true);
                intent.putExtra(ItemSearchActivity.SEARCH_HINT_TEXT, getString(R.string.search_users));
                intent.putExtra(ItemSearchActivity.SEARCH_URL, searchUrl);
                intent.putExtra(ItemSearchActivity.IS_USER, true);
                startActivityForResult(intent, REQUEST_CODE_SEARCH_WITHOUT_IDENT_USERS);
            }
        });

        // Identified by user (ident_user_id)
        mClearIdentUser.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mSearchFilters == null) return;

                mSearchFilters.identUser = null;
                refreshViewState();
            }
        });

        mIdentUserName.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String searchUrl = INaturalistService.API_HOST + "/users/autocomplete";
                Intent intent = new Intent(ExploreFiltersActivity.this, ItemSearchActivity.class);
                intent.putExtra(ItemSearchActivity.RETURN_RESULT, true);
                intent.putExtra(ItemSearchActivity.SEARCH_HINT_TEXT, getString(R.string.search_users));
                intent.putExtra(ItemSearchActivity.SEARCH_URL, searchUrl);
                intent.putExtra(ItemSearchActivity.IS_USER, true);
                startActivityForResult(intent, REQUEST_CODE_SEARCH_IDENT_USERS);
            }
        });

        // Taxa to exclude (without_taxon_id)
        mAddWithoutTaxon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mSearchFilters == null) return;
                showTaxonSearchDialog(mSearchFilters.withoutTaxa, R.string.filter_add_without_taxon);
            }
        });

        // Highest / lowest rank (first item = any, then one per rank in ExploreSearchFilters.RANKS)
        ArrayList<String> rankItems = new ArrayList<>();
        rankItems.add(getString(R.string.any));
        for (String rank : ExploreSearchFilters.RANKS) {
            rankItems.add(ExploreSearchFilters.rankLabel(rank));
        }
        ArrayAdapter<String> rankAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, rankItems);
        rankAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mHighestRank.setAdapter(rankAdapter);
        mLowestRank.setAdapter(rankAdapter);

        mHighestRank.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (mSearchFilters == null) return;

                mSearchFilters.hrank = (position <= 0) ? null : ExploreSearchFilters.RANKS[position - 1];
                refreshResetFiltersButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        mLowestRank.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (mSearchFilters == null) return;

                mSearchFilters.lrank = (position <= 0) ? null : ExploreSearchFilters.RANKS[position - 1];
                refreshResetFiltersButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Identified as taxa (ident_taxon_id) / only identified as taxa (ident_taxon_id_exclusive)
        mAddIdentTaxon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mSearchFilters == null) return;
                showTaxonSearchDialog(mSearchFilters.identTaxa, R.string.filter_add_ident_taxon);
            }
        });

        mAddIdentTaxonExclusive.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mSearchFilters == null) return;
                showTaxonSearchDialog(mSearchFilters.identTaxaExclusive, R.string.filter_add_ident_taxon_exclusive);
            }
        });

        mClearProject.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mSearchFilters == null) return;

                mSearchFilters.project = null;
                refreshViewState();
            }
        });

        mProjectName.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ExploreFiltersActivity.this, ItemSearchActivity.class);
                intent.putExtra(ItemSearchActivity.RETURN_RESULT, true);
                intent.putExtra(ItemSearchActivity.SEARCH_HINT_TEXT, getString(R.string.search_projects));
                intent.putExtra(ItemSearchActivity.SEARCH_URL, INaturalistService.API_HOST + "/projects/autocomplete");
                startActivityForResult(intent, REQUEST_CODE_SEARCH_PROJECTS);
            }
        });


        SharedPreferences prefs = mApp.getPrefs();
        final String currentUsername = prefs.getString("username", null);
        final String currentUserIconUrl = prefs.getString("user_icon_url", null);

        mShowMyObservationsCheckbox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (mSearchFilters == null) return;

                if (isChecked) {
                    // Show my observations
                    mHideMyObservationsCheckbox.setChecked(false);
                    mSearchFilters.hideObservationsUserId = null;

                    try {
                        JSONObject myUser = new JSONObject();
                        myUser.put("login", currentUsername);
                        myUser.put("icon_url", currentUserIconUrl);
                        mSearchFilters.user = myUser;
                    } catch (JSONException e) {
                        Logger.tag(TAG).error(e);
                    }
                } else {
                    mSearchFilters.user = null;
                }

                refreshViewState();
            }
        });

        mShowMyObservationsLabel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mShowMyObservationsCheckbox.performClick();
            }
        });

        mShowMyObservationsRow.setVisibility(currentUsername == null ? View.GONE : View.VISIBLE);


        mHideMyObservationsCheckbox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (mSearchFilters == null) return;

                if (isChecked) {
                    // Hide my observations
                    mSearchFilters.hideObservationsUserId = mApp.currentUserId();
                    mSearchFilters.user = null;
                    mShowMyObservationsCheckbox.setChecked(false);
                } else {
                    mSearchFilters.hideObservationsUserId = null;
                }

                refreshViewState();
            }
        });

        mHideMyObservationsLabel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mHideMyObservationsCheckbox.performClick();
            }
        });

        mHideMyObservationsRow.setVisibility(currentUsername == null ? View.GONE : View.VISIBLE);



        View.OnClickListener onDataQualityCheckbox = new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (mSearchFilters == null) return;

                String qualityGrade;
                CheckBox checkbox;

                if (view == mResearchGradeLabel) {
                    qualityGrade = ExploreSearchFilters.QUALITY_GRADE_RESEARCH;
                    checkbox = mResearchGradeCheckbox;
                } else if (view == mNeedsIdLabel) {
                    qualityGrade = ExploreSearchFilters.QUALITY_GRADE_NEEDS_ID;
                    checkbox = mNeedsIdCheckbox;
                } else {
                    qualityGrade = ExploreSearchFilters.QUALITY_GRADE_CASUAL;
                    checkbox = mCasualGradeCheckbox;
                }

                checkbox.setChecked(!checkbox.isChecked());

                if (checkbox.isChecked()) {
                    mSearchFilters.qualityGrade.add(qualityGrade);
                } else {
                    mSearchFilters.qualityGrade.remove(qualityGrade);
                }

                refreshViewState();
            }
        };

        mResearchGradeLabel.setOnClickListener(onDataQualityCheckbox);
        mNeedsIdLabel.setOnClickListener(onDataQualityCheckbox);
        mCasualGradeLabel.setOnClickListener(onDataQualityCheckbox);

        CompoundButton.OnCheckedChangeListener onDataQualityCheckboxChange = new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton view, boolean isChecked) {
                String qualityGrade;

                if (view == mResearchGradeCheckbox) {
                    qualityGrade = ExploreSearchFilters.QUALITY_GRADE_RESEARCH;
                } else if (view == mNeedsIdCheckbox) {
                    qualityGrade = ExploreSearchFilters.QUALITY_GRADE_NEEDS_ID;
                } else {
                    qualityGrade = ExploreSearchFilters.QUALITY_GRADE_CASUAL;
                }

                if (isChecked) {
                    mSearchFilters.qualityGrade.add(qualityGrade);
                } else {
                    mSearchFilters.qualityGrade.remove(qualityGrade);
                }
                refreshResetFiltersButton();
            }
        };
        mResearchGradeCheckbox.setOnCheckedChangeListener(onDataQualityCheckboxChange);
        mNeedsIdCheckbox.setOnCheckedChangeListener(onDataQualityCheckboxChange);
        mCasualGradeCheckbox.setOnCheckedChangeListener(onDataQualityCheckboxChange);

        mHasPhotosLabel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (mSearchFilters == null) return;

                mHasPhotosCheckbox.setChecked(!mHasPhotosCheckbox.isChecked());

                mSearchFilters.hasPhotos = mHasPhotosCheckbox.isChecked();
                refreshViewState();
            }
        });
        mHasPhotosCheckbox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                mSearchFilters.hasPhotos = isChecked;
                refreshResetFiltersButton();
            }
        });

        mHasSoundsLabel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (mSearchFilters == null) return;

                mHasSoundsCheckbox.setChecked(!mHasSoundsCheckbox.isChecked());

                mSearchFilters.hasSounds = mHasSoundsCheckbox.isChecked();
                refreshViewState();
            }
        });
        mHasSoundsCheckbox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                mSearchFilters.hasSounds = isChecked;
                refreshResetFiltersButton();
            }
        });

        // Show date/calendar picker dialog
        View.OnTouchListener onShowDate = new View.OnTouchListener() {
            @Override
            public boolean onTouch(final View view, MotionEvent event) {
                if (event.getAction() != MotionEvent.ACTION_UP) {
                    return false;
                }
                if (mSearchFilters == null) return false;

                Bundle args = new Bundle();
                Date initialDate = null, minDate = null, maxDate = new Date();

                // Set the initial dates for the calendar view
                if (view == mDateExact) initialDate = mSearchFilters.observedOn;
                if (view == mDateMin) {
                    initialDate = mSearchFilters.observedOnMinDate;
                    maxDate = mSearchFilters.observedOnMaxDate != null ? mSearchFilters.observedOnMaxDate : new Date();
                }
                if (view == mDateMax) {
                    initialDate = mSearchFilters.observedOnMaxDate;
                    minDate = mSearchFilters.observedOnMinDate;
                    maxDate = new Date();
                }

                args.putSerializable("date", initialDate != null ? initialDate : new Date());
                if (minDate != null) args.putSerializable("min_date", minDate);
                if (maxDate != null) args.putSerializable("max_date", maxDate);

                DatePickerFragment newFragment = new DatePickerFragment();
                newFragment.setArguments(args);
                newFragment.setOnDateSetListener(new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker dp, int year, int month, int dayOfMonth) {
                        if (mSearchFilters == null) return;

                        Calendar calendar = Calendar.getInstance();
                        calendar.set(year, month, dayOfMonth);
                        Date date = calendar.getTime();

                        // Update the date
                        if (view == mDateExact) {
                            mSearchFilters.observedOn = date;
                            mSearchFilters.dateFilterType = ExploreSearchFilters.DATE_TYPE_EXACT_DATE;
                        } else if (view == mDateMin) {
                            mSearchFilters.observedOnMinDate = date;
                            mSearchFilters.dateFilterType = ExploreSearchFilters.DATE_TYPE_MIN_MAX_DATE;
                        } else if (view == mDateMax) {
                            mSearchFilters.observedOnMaxDate = date;
                            mSearchFilters.dateFilterType = ExploreSearchFilters.DATE_TYPE_MIN_MAX_DATE;
                        }

                        refreshViewState();
                    }
                });

                newFragment.show(getSupportFragmentManager(), "datePicker");
                return true;
            }
        };

        mDateExact.setOnTouchListener(onShowDate);
        mDateMin.setOnTouchListener(onShowDate);
        mDateMax.setOnTouchListener(onShowDate);
        mDateMonths.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() != MotionEvent.ACTION_UP) {
                    return false;
                }
                if (mSearchFilters == null) return false;

                List<String> monthsNames = new ArrayList<>();
                for (int i = 1; i <= 12; i++) {
                    monthsNames.add(monthToString(i));
                }
                Set<Integer> selectedPositions = new HashSet<>();
                for (Integer month : mSearchFilters.observedOnMonths) {
                    selectedPositions.add(month - 1);
                }
                mHelper.multipleChoiceSelection(getString(R.string.choose_months), monthsNames, selectedPositions, new ActivityHelper.OnMultipleChoices() {
                    @Override
                    public void onMultipleChoices(Set<Integer> selectedPositions) {
                        mSearchFilters.observedOnMonths.clear();
                        for (Integer position : selectedPositions) {
                            mSearchFilters.observedOnMonths.add(position + 1);
                        }
                        mSearchFilters.dateFilterType = ExploreSearchFilters.DATE_TYPE_MONTHS;
                        refreshViewState();
                    }
                });
                return true;
            }
        });

        LinearLayoutManager layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        mTaxonicIcons.setLayoutManager(layoutManager);

        mApplyFilters.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mSearchFilters == null) return;

                // Return the search filters
                if (!mSearchFilters.iconicTaxa.isEmpty()) {
                    // Iconic taxa have been chosen - clear out the taxon filter
                    mSearchFilters.taxon = null;
                }

                Intent data = new Intent();
                data.putExtra(SEARCH_FILTERS, mSearchFilters);
                setResult(RESULT_OK, data);
                finish();
            }
        });


        mAnnotationName.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() != MotionEvent.ACTION_UP) {
                    return false;
                }
                if (mSearchFilters == null) return false;
                if (mAllAnnotations == null) return false;

                String[] items = new String[mAllAnnotations.getJSONArray().length() + 1];

                items[0] = getString(R.string.any);

                for (int i = 0; i < mAllAnnotations.getJSONArray().length(); i++) {
                    JSONObject item = mAllAnnotations.getJSONArray().optJSONObject(i);
                    String translatedName = AnnotationsAdapter.getAnnotationTranslatedValue(mApp, item.optString("label"), false);
                    items[i + 1] = translatedName;
                }

                mHelper.selection(getString(R.string.annotation_name), items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        if (mSearchFilters == null) return;

                        if (i == 0) {
                            // None
                            mSearchFilters.annotationNameId = null;
                            mSearchFilters.annotationName = null;
                        } else {
                            // A specific annotation name
                            mSearchFilters.annotationNameId = mAllAnnotations.getJSONArray().optJSONObject(i - 1).optInt("id");
                            String translatedName = AnnotationsAdapter.getAnnotationTranslatedValue(mApp, mAllAnnotations.getJSONArray().optJSONObject(i - 1).optString("label"), false);
                            mSearchFilters.annotationName = translatedName;
                        }

                        mSearchFilters.annotationValueId = null;
                        mSearchFilters.annotationValue = null;

                        refreshViewState();
                    }
                });

                return true;
            }
        });

        mSortByProperty.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (mSearchFilters == null) return;

                List<String> sortBy = Arrays.asList(getResources().getStringArray(R.array.explore_order_by_values));
                mSearchFilters.orderBy = sortBy.get(position);
                refreshResetFiltersButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        mSortByOrder.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (mSearchFilters == null) return;

                List<String> sort = Arrays.asList(getResources().getStringArray(R.array.explore_order_values));
                mSearchFilters.order = sort.get(position);
                refreshResetFiltersButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        mGeoprivacy.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (mSearchFilters == null) return;

                String value = getResources().getStringArray(R.array.explore_geoprivacy_values)[position];
                mSearchFilters.geoprivacy = value.isEmpty() ? null : value;
                refreshResetFiltersButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        mTaxonGeoprivacy.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (mSearchFilters == null) return;

                String value = getResources().getStringArray(R.array.explore_geoprivacy_values)[position];
                mSearchFilters.taxonGeoprivacy = value.isEmpty() ? null : value;
                refreshResetFiltersButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        mAnnotationValue.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() != MotionEvent.ACTION_UP) {
                    return false;
                }
                if (mSearchFilters == null) return false;
                if (mAllAnnotations == null) return false;
                if (mSearchFilters.annotationNameId == null) return false;


                JSONObject annotation = null;
                for (int i = 0; i < mAllAnnotations.getJSONArray().length(); i++) {
                    annotation = mAllAnnotations.getJSONArray().optJSONObject(i);

                    if (annotation.optInt("id") == mSearchFilters.annotationNameId) {
                        break;
                    }
                }

                if (annotation == null) return false;

                final JSONArray values = annotation.optJSONArray("values");

                String[] items = new String[values.length() + 1];
                items[0] = getString(R.string.any);

                for (int i = 0; i < values.length(); i++) {
                    JSONObject value = values.optJSONObject(i);
                    String translatedValue = AnnotationsAdapter.getAnnotationTranslatedValue(mApp, value.optString("label"), true);
                    items[i + 1] = translatedValue;
                }

                String translatedName = AnnotationsAdapter.getAnnotationTranslatedValue(mApp, annotation.optString("label"), false);

                mHelper.selection(translatedName, items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        if (mSearchFilters == null) return;

                        if (i == 0) {
                            // None
                            mSearchFilters.annotationValueId = null;
                            mSearchFilters.annotationValue = null;
                        } else {
                            // A specific annotation value
                            mSearchFilters.annotationValueId = values.optJSONObject(i - 1).optInt("id");
                            String translateValue = AnnotationsAdapter.getAnnotationTranslatedValue(mApp, values.optJSONObject(i - 1).optString("label"), true);
                            mSearchFilters.annotationValue = translateValue;
                        }

                        refreshViewState();
                    }
                });

                return true;
            }
        });

    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        Bridge.saveInstanceState(this, outState);
    }

    @Override
    public void onPause() {
        super.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mApp == null) {
            mApp = (INaturalistApp) getApplicationContext();
        }

        refreshViewState();
    }

    private void refreshViewState() {
        List<Pair<String, Boolean>> iconicTaxa = new ArrayList<>();

        if (mSearchFilters == null) return;

        resolveAnnotationLabels();

        for (int i = 0; i < ICONIC_TAXA.length; i++) {
            iconicTaxa.add(new Pair<>(ICONIC_TAXA[i], mSearchFilters.iconicTaxa.contains(ICONIC_TAXA[i])));
        }

        mTaxonicIcons.setAdapter(new IconicTaxonAdapter(this, iconicTaxa, new IconicTaxonAdapter.OnIconicTaxonSelected() {
            @Override
            public void onIconicITaxonSelected(String iconicTaxa, boolean selected) {
                if (selected) {
                    mSearchFilters.iconicTaxa.add(iconicTaxa);
                } else {
                    mSearchFilters.iconicTaxa.remove(iconicTaxa);
                }

                mTaxonicIcons.getAdapter().notifyDataSetChanged();
                refreshResetFiltersButton();
            }
        }));

        if (mSearchFilters.project == null) {
            mClearProject.setVisibility(View.GONE);
            mProjectName.setText("");
            mProjectPic.setImageResource(R.drawable.ic_work_black_24dp);
            mProjectPic.setColorFilter(Color.parseColor("#5D5D5D"));
        } else {
            mClearProject.setVisibility(View.VISIBLE);
            BindingAdapterUtils.increaseTouch(mClearProject, 80);
            mProjectName.setText(mSearchFilters.project.optString("title"));
            mProjectPic.setColorFilter(null);

            String iconUrl = mSearchFilters.project.has("icon") ? mSearchFilters.project.optString("icon") : mSearchFilters.project.optString("icon_url");
            if (iconUrl == null) {
                mProjectPic.setImageResource(R.drawable.ic_work_black_24dp);
            } else {
                Picasso.with(this).
                        load(iconUrl).
                        placeholder(R.drawable.ic_work_black_24dp).
                        into(mProjectPic);
            }
        }

        if (mSearchFilters.hideObservationsUserId == null) {
            mHideMyObservationsCheckbox.setChecked(false);
        } else {
            mHideMyObservationsCheckbox.setChecked(true);
        }

        if (mSearchFilters.user == null) {
            mClearUser.setVisibility(View.GONE);
            mUserName.setText("");
            mUserPic.setImageResource(R.drawable.ic_account_circle_black_48dp);
            mUserPic.setColorFilter(Color.parseColor("#5D5D5D"));
            mShowMyObservationsCheckbox.setChecked(false);
        } else {
            mClearUser.setVisibility(View.VISIBLE);
            BindingAdapterUtils.increaseTouch(mClearUser, 80);
            mUserName.setText(mSearchFilters.user.optString("login"));
            mUserPic.setColorFilter(null);

            String iconUrl = mSearchFilters.user.has("icon") ? mSearchFilters.user.optString("icon") : mSearchFilters.user.optString("icon_url");
            if ((iconUrl == null) || (iconUrl.length() == 0)) {
                mUserPic.setImageResource(R.drawable.ic_account_circle_black_48dp);
            } else {
                Picasso.with(this).
                        load(iconUrl).
                        placeholder(R.drawable.ic_account_circle_black_48dp).
                        fit().
                        centerCrop().
                        transform(new UserActivitiesAdapter.CircleTransform()).
                        into(mUserPic);
            }

            String filterUser = mSearchFilters.user.optString("login");
            if ((mApp.currentUserLogin() != null) && (filterUser.equals(mApp.currentUserLogin()))) {
                mShowMyObservationsCheckbox.setChecked(true);
            } else {
                mShowMyObservationsCheckbox.setChecked(false);
            }
        }

        if (mSearchFilters.withoutIdentUser == null) {
            mClearWithoutIdentUser.setVisibility(View.GONE);
            mWithoutIdentUserName.setText("");
            mWithoutIdentUserPic.setImageResource(R.drawable.ic_account_circle_black_48dp);
            mWithoutIdentUserPic.setColorFilter(Color.parseColor("#5D5D5D"));
        } else {
            mClearWithoutIdentUser.setVisibility(View.VISIBLE);
            BindingAdapterUtils.increaseTouch(mClearWithoutIdentUser, 80);
            mWithoutIdentUserName.setText(mSearchFilters.withoutIdentUser.optString("login"));
            mWithoutIdentUserPic.setColorFilter(null);

            String iconUrl = mSearchFilters.withoutIdentUser.has("icon") ? mSearchFilters.withoutIdentUser.optString("icon") : mSearchFilters.withoutIdentUser.optString("icon_url");
            if ((iconUrl == null) || (iconUrl.length() == 0)) {
                mWithoutIdentUserPic.setImageResource(R.drawable.ic_account_circle_black_48dp);
            } else {
                Picasso.with(this).
                        load(iconUrl).
                        placeholder(R.drawable.ic_account_circle_black_48dp).
                        fit().
                        centerCrop().
                        transform(new UserActivitiesAdapter.CircleTransform()).
                        into(mWithoutIdentUserPic);
            }
        }

        refreshTaxaLists();

        refreshUserRow(mSearchFilters.identUser, mIdentUserPic, mIdentUserName, mClearIdentUser);
        mHighestRank.setSelection(rankIndex(mSearchFilters.hrank));
        mLowestRank.setSelection(rankIndex(mSearchFilters.lrank));
        List<String> geoprivacyValues = Arrays.asList(getResources().getStringArray(R.array.explore_geoprivacy_values));
        mGeoprivacy.setSelection(Math.max(0, geoprivacyValues.indexOf(mSearchFilters.geoprivacy != null ? mSearchFilters.geoprivacy : "")));
        mTaxonGeoprivacy.setSelection(Math.max(0, geoprivacyValues.indexOf(mSearchFilters.taxonGeoprivacy != null ? mSearchFilters.taxonGeoprivacy : "")));

        mResearchGradeCheckbox.setChecked(mSearchFilters.qualityGrade.contains(ExploreSearchFilters.QUALITY_GRADE_RESEARCH));
        mNeedsIdCheckbox.setChecked(mSearchFilters.qualityGrade.contains(ExploreSearchFilters.QUALITY_GRADE_NEEDS_ID));
        mCasualGradeCheckbox.setChecked(mSearchFilters.qualityGrade.contains(ExploreSearchFilters.QUALITY_GRADE_CASUAL));

        mHasPhotosCheckbox.setChecked(mSearchFilters.hasPhotos);
        mHasSoundsCheckbox.setChecked(mSearchFilters.hasSounds);

        mOptionDateAny.setChecked(false);
        mOptionDateExact.setChecked(false);
        mOptionDateMinMax.setChecked(false);
        mOptionDateMonths.setChecked(false);

        switch (mSearchFilters.dateFilterType) {
            case ExploreSearchFilters.DATE_TYPE_ANY:
                mOptionDateAny.setChecked(true);
                break;
            case ExploreSearchFilters.DATE_TYPE_EXACT_DATE:
                mOptionDateExact.setChecked(true);
                break;
             case ExploreSearchFilters.DATE_TYPE_MIN_MAX_DATE:
                mOptionDateMinMax.setChecked(true);
                break;
             case ExploreSearchFilters.DATE_TYPE_MONTHS:
                mOptionDateMonths.setChecked(true);
                break;
        }

        View.OnClickListener onDateOptionSelected = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (v == mOptionDateAny) mSearchFilters.dateFilterType = ExploreSearchFilters.DATE_TYPE_ANY;
                if (v == mOptionDateExact) mSearchFilters.dateFilterType = ExploreSearchFilters.DATE_TYPE_EXACT_DATE;
                if (v == mOptionDateMinMax) mSearchFilters.dateFilterType = ExploreSearchFilters.DATE_TYPE_MIN_MAX_DATE;
                if (v == mOptionDateMonths) mSearchFilters.dateFilterType = ExploreSearchFilters.DATE_TYPE_MONTHS;

                refreshViewState();
            }
        };

        mOptionDateAny.setOnClickListener(onDateOptionSelected);
        mOptionDateExact.setOnClickListener(onDateOptionSelected);
        mOptionDateMinMax.setOnClickListener(onDateOptionSelected);
        mOptionDateMonths.setOnClickListener(onDateOptionSelected);

        setSpinnerDate(mDateExact, mSearchFilters.observedOn, R.string.exact_date);
        setSpinnerDate(mDateMin, mSearchFilters.observedOnMinDate, R.string.start);
        setSpinnerDate(mDateMax, mSearchFilters.observedOnMaxDate, R.string.end);

        SortedSet<Integer> sortedMonths = new TreeSet<>(mSearchFilters.observedOnMonths);
        List<String> months = new ArrayList<>();
        for (int month : sortedMonths) {
            months.add(monthToString(month));
        }

        if (months.size() == 0) {
            setSpinnerText(mDateMonths, getString(R.string.months));
        } else {
            setSpinnerText(mDateMonths, StringUtils.join(months, ", "));
        }

        if ((mSearchFilters.annotationNameId == null) || (mAllAnnotations == null)) {
            // No annotation name selected
            setSpinnerText(mAnnotationName, getString(R.string.any));
            mAnnotationEqual.setVisibility(View.GONE);
            mAnnotationValue.setVisibility(View.GONE);
        } else {
            // Show a specific annotation name with an option to select annotation value
            if (mSearchFilters.annotationName != null) {
                setSpinnerText(mAnnotationName, mSearchFilters.annotationName);
                mAnnotationEqual.setVisibility(View.VISIBLE);
                mAnnotationValue.setVisibility(View.VISIBLE);

                if (mSearchFilters.annotationValueId != null) {
                    if (mSearchFilters.annotationValue != null) {
                        setSpinnerText(mAnnotationValue, mSearchFilters.annotationValue);
                    }

                } else {
                    setSpinnerText(mAnnotationValue, getString(R.string.any));
                }
            }
        }

        List<String> sortBy = Arrays.asList(getResources().getStringArray(R.array.explore_order_by_values));
        mSortByProperty.setSelection(sortBy.indexOf(mSearchFilters.orderBy));

        List<String> sortByOrder = Arrays.asList(getResources().getStringArray(R.array.explore_order_values));
        mSortByOrder.setSelection(sortByOrder.indexOf(mSearchFilters.order));

        // Precision limit + app id (don't touch the text while the user is typing in it)
        mUpdatingFields = true;
        setTextIfChanged(mMaxAccuracy, mSearchFilters.maxPositionalAccuracy);
        mUpdatingFields = false;

        List<String> oauthAppValues = Arrays.asList(getResources().getStringArray(R.array.explore_oauth_app_values));
        mOauthApplicationId.setSelection(Math.max(0, oauthAppValues.indexOf(mSearchFilters.oauthApplicationId != null ? String.valueOf(mSearchFilters.oauthApplicationId) : "")));

        refreshResetFiltersButton();
    }

    // The URL can be edited to contain annotation ids without labels - fill the labels back in
    private void resolveAnnotationLabels() {
        if ((mSearchFilters == null) || (mAllAnnotations == null) || (mSearchFilters.annotationNameId == null)) return;

        for (int i = 0; i < mAllAnnotations.getJSONArray().length(); i++) {
            JSONObject annotation = mAllAnnotations.getJSONArray().optJSONObject(i);
            if ((annotation == null) || (annotation.optInt("id") != mSearchFilters.annotationNameId)) continue;

            if (mSearchFilters.annotationName == null) {
                mSearchFilters.annotationName = AnnotationsAdapter.getAnnotationTranslatedValue(mApp, annotation.optString("label"), false);
            }

            JSONArray values = annotation.optJSONArray("values");
            if ((values != null) && (mSearchFilters.annotationValueId != null) && (mSearchFilters.annotationValue == null)) {
                for (int j = 0; j < values.length(); j++) {
                    JSONObject value = values.optJSONObject(j);
                    if ((value != null) && (value.optInt("id") == mSearchFilters.annotationValueId)) {
                        mSearchFilters.annotationValue = AnnotationsAdapter.getAnnotationTranslatedValue(mApp, value.optString("label"), true);
                    }
                }
            }
            break;
        }
    }

    // ---- Taxa lists (ident_taxon_id / ident_taxon_id_exclusive): a list of removable rows + a search dialog

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // Shows (or clears) the picked user in one of the "user" filter rows
    private void refreshUserRow(JSONObject user, ImageView pic, TextView name, ImageView clear) {
        if (user == null) {
            clear.setVisibility(View.GONE);
            name.setText("");
            pic.setImageResource(R.drawable.ic_account_circle_black_48dp);
            pic.setColorFilter(Color.parseColor("#5D5D5D"));
            return;
        }

        clear.setVisibility(View.VISIBLE);
        BindingAdapterUtils.increaseTouch(clear, 80);
        name.setText(user.optString("login"));
        pic.setColorFilter(null);

        String iconUrl = user.has("icon") ? user.optString("icon") : user.optString("icon_url");
        if ((iconUrl == null) || (iconUrl.length() == 0)) {
            pic.setImageResource(R.drawable.ic_account_circle_black_48dp);
        } else {
            Picasso.with(this).
                    load(iconUrl).
                    placeholder(R.drawable.ic_account_circle_black_48dp).
                    fit().
                    centerCrop().
                    transform(new UserActivitiesAdapter.CircleTransform()).
                    into(pic);
        }
    }

    // Spinner position of a rank (0 = any)
    private static int rankIndex(String rank) {
        if (rank == null) return 0;
        for (int i = 0; i < ExploreSearchFilters.RANKS.length; i++) {
            if (ExploreSearchFilters.RANKS[i].equals(rank)) return i + 1;
        }
        return 0;
    }

    private void refreshTaxaLists() {
        if (mSearchFilters == null) return;

        List<String> unknownNames = new ArrayList<>();
        refreshTaxaList(mIdentTaxaContainer, mSearchFilters.identTaxa, unknownNames);
        refreshTaxaList(mIdentTaxaExclusiveContainer, mSearchFilters.identTaxaExclusive, unknownNames);
        refreshTaxaList(mWithoutTaxaContainer, mSearchFilters.withoutTaxa, unknownNames);

        if (!unknownNames.isEmpty()) resolveTaxonNames(unknownNames);
    }

    // Rebuilds the rows of a taxa list. IDs without a known name (e.g. typed into the URL) are added to unknownNames
    private void refreshTaxaList(android.widget.LinearLayout container, final java.util.LinkedHashMap<String, String> taxa, List<String> unknownNames) {
        if ((container == null) || (taxa == null)) return;

        container.removeAllViews();

        for (final java.util.Map.Entry<String, String> taxon : new ArrayList<>(taxa.entrySet())) {
            final String taxonId = taxon.getKey();
            boolean hasName = !android.text.TextUtils.isEmpty(taxon.getValue());
            if (!hasName && !mResolvedTaxa.contains(taxonId) && !unknownNames.contains(taxonId)) unknownNames.add(taxonId);

            android.widget.LinearLayout row = new android.widget.LinearLayout(this);
            row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(6), 0, dp(6));

            TextView name = new TextView(this);
            name.setText(hasName ? taxon.getValue() : ("#" + taxonId));
            name.setTextSize(16);
            name.setTextColor(Color.parseColor("#000000"));
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(name, new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            android.widget.ImageButton remove = new android.widget.ImageButton(this);
            remove.setImageResource(R.drawable.ic_clear_white_48dp);
            remove.setColorFilter(Color.parseColor("#61000000"));
            remove.setBackgroundColor(Color.TRANSPARENT);
            remove.setScaleType(ImageView.ScaleType.FIT_CENTER);
            remove.setContentDescription(getString(R.string.filter_remove_taxon));
            remove.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    taxa.remove(taxonId);
                    refreshViewState();
                }
            });
            row.addView(remove, new android.widget.LinearLayout.LayoutParams(dp(24), dp(24)));

            container.addView(row, new android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    // Taxon IDs that came from an edited URL don't have a name - look them up
    private void resolveTaxonNames(final List<String> ids) {
        mResolvedTaxa.addAll(ids);

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject response = fetchJson(INaturalistService.API_HOST + "/taxa/" + android.text.TextUtils.join(",", ids) +
                            "?locale=" + mApp.getPrefLocale());
                    final JSONArray results = response.optJSONArray("results");
                    if (results == null) return;

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (isFinishing() || (mSearchFilters == null)) return;

                            for (int i = 0; i < results.length(); i++) {
                                JSONObject taxon = results.optJSONObject(i);
                                if (taxon == null) continue;
                                String id = String.valueOf(taxon.optInt("id"));
                                String label = taxonLabel(taxon);
                                if (mSearchFilters.identTaxa.containsKey(id)) mSearchFilters.identTaxa.put(id, label);
                                if (mSearchFilters.identTaxaExclusive.containsKey(id)) mSearchFilters.identTaxaExclusive.put(id, label);
                                if (mSearchFilters.withoutTaxa.containsKey(id)) mSearchFilters.withoutTaxa.put(id, label);
                            }
                            refreshTaxaLists();
                        }
                    });
                } catch (Exception e) {
                    Logger.tag(TAG).error(e);
                }
            }
        }).start();
    }

    private static String taxonLabel(JSONObject taxon) {
        String name = taxon.optString("name");
        String common = taxon.optString("preferred_common_name");
        if (android.text.TextUtils.isEmpty(common) || common.equals("null")) return name;
        return common + " (" + name + ")";
    }

    private static JSONObject fetchJson(String urlString) throws Exception {
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(urlString).openConnection();
        try {
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("Accept", "application/json");
            java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            reader.close();
            return new JSONObject(body.toString());
        } finally {
            conn.disconnect();
        }
    }

    // Search-as-you-type dialog (public taxa autocomplete endpoint). The picked taxon is added to the given list.
    private void showTaxonSearchDialog(final java.util.LinkedHashMap<String, String> targetTaxa, int titleResId) {
        final Handler handler = new Handler(android.os.Looper.getMainLooper());
        final ArrayList<JSONObject> results = new ArrayList<>();
        final int[] requestId = {0};

        android.widget.LinearLayout content = new android.widget.LinearLayout(this);
        content.setOrientation(android.widget.LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(12), dp(20), 0);

        final EditText query = new EditText(this);
        query.setHint(R.string.filter_search_taxa);
        query.setSingleLine(true);
        query.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        content.addView(query, new android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final android.widget.ListView list = new android.widget.ListView(this);
        content.addView(list, new android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(320)));

        final ArrayAdapter<JSONObject> adapter = new ArrayAdapter<JSONObject>(this, android.R.layout.simple_list_item_2, android.R.id.text1, results) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                JSONObject taxon = getItem(position);
                String name = taxon.optString("name");
                String common = taxon.optString("preferred_common_name");
                boolean hasCommon = !android.text.TextUtils.isEmpty(common) && !common.equals("null");
                String rank = StringUtils.capitalize(taxon.optString("rank"));

                ((TextView) view.findViewById(android.R.id.text1)).setText(hasCommon ? common : name);
                ((TextView) view.findViewById(android.R.id.text2)).setText((hasCommon ? name + " · " : "") + rank);
                return view;
            }
        };
        list.setAdapter(adapter);

        final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle(titleResId)
                .setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                JSONObject taxon = results.get(position);
                if (mSearchFilters != null) {
                    targetTaxa.put(String.valueOf(taxon.optInt("id")), taxonLabel(taxon));
                    refreshViewState();
                }
                dialog.dismiss();
            }
        });

        final Runnable[] pending = {null};
        query.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                if (pending[0] != null) handler.removeCallbacks(pending[0]);

                final String text = s.toString().trim();
                final int thisRequest = ++requestId[0];
                if (text.length() < 2) {
                    results.clear();
                    adapter.notifyDataSetChanged();
                    return;
                }

                // Wait until the user pauses typing
                pending[0] = new Runnable() {
                    @Override
                    public void run() {
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    JSONObject response = fetchJson(INaturalistService.API_HOST + "/taxa/autocomplete?per_page=30&q=" +
                                            java.net.URLEncoder.encode(text, "UTF-8") +
                                            "&locale=" + mApp.getPrefLocale());
                                    final JSONArray found = response.optJSONArray("results");

                                    runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() {
                                            // Ignore stale answers (user kept typing / closed the dialog)
                                            if ((thisRequest != requestId[0]) || !dialog.isShowing()) return;

                                            results.clear();
                                            for (int i = 0; (found != null) && (i < found.length()); i++) {
                                                JSONObject taxon = found.optJSONObject(i);
                                                if (taxon != null) results.add(taxon);
                                            }
                                            adapter.notifyDataSetChanged();
                                        }
                                    });
                                } catch (Exception e) {
                                    Logger.tag(TAG).error(e);
                                }
                            }
                        }).start();
                    }
                };
                handler.postDelayed(pending[0], 350);
            }
        });

        dialog.show();
        query.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
    }

    private static Integer parseIntOrNull(String text) {
        try {
            return Integer.valueOf(text.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private void setTextIfChanged(EditText editText, Integer value) {
        String newText = value == null ? "" : String.valueOf(value);
        if (!editText.getText().toString().equals(newText)) {
            editText.setText(newText);
        }
    }

    // The full search URL that matches the current filters
    private String getFiltersUrl() {
        return INaturalistService.HOST + "/observations?" + mSearchFilters.toUrlQueryString();
    }

    private void refreshUrlText() {
        if (mSearchFilters == null) return;

        // Don't rewrite (and re-order) what the user is currently typing
        if ((System.currentTimeMillis() - mLastUrlEditTime) < 1500) return;

        String url = getFiltersUrl();
        if (!mFiltersUrl.getText().toString().equals(url)) {
            mUpdatingFields = true;
            mFiltersUrl.setText(url);
            mUpdatingFields = false;
        }
    }

    private void refreshResetFiltersButton() {
        if (mSearchFilters == null) return;

        if (mResetFilters != null) {
            mResetFilters.setEnabled(mSearchFilters.isDirty());
        }

        refreshUrlText();
    }

    private String monthToString(int month) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.MONTH, month - 1); // Calendar has zero-based indexing for months

        return new SimpleDateFormat("MMMM").format(cal.getTime());
    }

    private void setSpinnerDate(Spinner spinner, Date date, int defaultValue) {
        if (mSearchFilters == null) return;

        setSpinnerText(spinner, date != null ? mSearchFilters.formatDate(date) : getString(defaultValue));
    }

    private void setSpinnerText(Spinner spinner, String text) {
        spinner.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, new String[]{ text }));;
        spinner.setSelection(0);
    }


    private void resetFilters() {
        if (mSearchFilters == null) return;

        mSearchFilters.resetToDefault();
        mLastUrlEditTime = 0; // Make sure the URL box gets refreshed right away
        refreshViewState();
    }


    private static class IconicTaxonAdapter extends RecyclerView.Adapter<IconicTaxonAdapter.IconicTaxonViewHolder> {
        private final Context mContext;
        private final OnIconicTaxonSelected mOnSelected;
        private List<Pair<String, Boolean>> mItems;
        
        public interface OnIconicTaxonSelected {
            public void onIconicITaxonSelected(String iconicTaxa, boolean selected);
        }

        public IconicTaxonAdapter(Context context, List<Pair<String, Boolean>> objects, OnIconicTaxonSelected onSelected) {
            mContext = context;
            mItems = objects;
            mOnSelected = onSelected;
        }

        @Override
        public IconicTaxonViewHolder onCreateViewHolder(ViewGroup viewGroup, int position) {
            View view = LayoutInflater.from(viewGroup.getContext()).inflate(R.layout.iconic_taxon_item, viewGroup, false);
            IconicTaxonViewHolder viewHolder = new IconicTaxonViewHolder(view);
            return viewHolder;
        }

        @Override
        public void onBindViewHolder(IconicTaxonViewHolder viewHolder, final int position) {
            Pair<String, Boolean> pair = mItems.get(position);
            final String iconicTaxonName = pair.first;
            final boolean isSelected = pair.second;

            Picasso.with(mContext)
                    .load(TaxonUtils.taxonicIconNameToResource(iconicTaxonName))
                    .fit()
                    .into(viewHolder.imageView);

            viewHolder.background.setBackgroundResource(isSelected ? R.drawable.selected_light_green_with_border : 0);

            viewHolder.background.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // Update the selected value for this iconic taxon
                    Pair<String, Boolean> newPair = new Pair<>(iconicTaxonName, !isSelected);
                    mItems.set(position, newPair);

                    mOnSelected.onIconicITaxonSelected(iconicTaxonName, !isSelected);
                }
            });
        }

        @Override
        public int getItemCount() {
            return (mItems != null ? mItems.size() : 0);
        }

        class IconicTaxonViewHolder extends RecyclerView.ViewHolder {
            protected ImageView imageView;
            protected ViewGroup background;

            public IconicTaxonViewHolder(View v) {
                super(v);

                imageView = (ImageView) v.findViewById(R.id.iconic_taxon);
                background = (ViewGroup) v.findViewById(R.id.background);
            }
        }
    }

    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);

        if (mSearchFilters == null) return;

        if (requestCode == REQUEST_CODE_SEARCH_PROJECTS) {
            if (resultCode == RESULT_OK) {
                try {
                    mSearchFilters.project = new JSONObject(data.getStringExtra(ItemSearchActivity.RESULT));
                    refreshViewState();
                } catch (JSONException e) {
                    Logger.tag(TAG).error(e);
                }
            }
        } else if (requestCode == REQUEST_CODE_SEARCH_IDENT_USERS) {
            if (resultCode == RESULT_OK) {
                try {
                    mSearchFilters.identUser = new JSONObject(data.getStringExtra(ItemSearchActivity.RESULT));
                    refreshViewState();
                } catch (JSONException e) {
                    Logger.tag(TAG).error(e);
                }
            }
        } else if (requestCode == REQUEST_CODE_SEARCH_WITHOUT_IDENT_USERS) {
            if (resultCode == RESULT_OK) {
                try {
                    mSearchFilters.withoutIdentUser = new JSONObject(data.getStringExtra(ItemSearchActivity.RESULT));
                    refreshViewState();
                } catch (JSONException e) {
                    Logger.tag(TAG).error(e);
                }
            }
        } else if (requestCode == REQUEST_CODE_SEARCH_USERS) {
            if (resultCode == RESULT_OK) {
                try {
                    mSearchFilters.user = new JSONObject(data.getStringExtra(ItemSearchActivity.RESULT));
                    if (mApp.loggedIn()) {
                        if ((mSearchFilters.user != null) && (mSearchFilters.user.optString("login").equals(mApp.currentUserLogin()))) {
                            // User selected his own username
                            mHideMyObservationsCheckbox.setChecked(false);
                            mSearchFilters.hideObservationsUserId = null;
                        }
                    }
                    refreshViewState();
                } catch (JSONException e) {
                    Logger.tag(TAG).error(e);
                }
            }
        }
	}


    public static class DatePickerFragment extends DialogFragment implements DatePickerDialog.OnDateSetListener {

        private DatePickerDialog.OnDateSetListener mOnDateSetListener = null;

        public void setOnDateSetListener(DatePickerDialog.OnDateSetListener listener) {
            mOnDateSetListener = listener;
        }

        @Override
        public Dialog onCreateDialog(Bundle savedInstanceState) {
            Date initialDate;
            Date minDate = null, maxDate = null;

            Bundle args = getArguments();
            if (args == null) {
                Calendar c = Calendar.getInstance();
                initialDate = c.getTime();
            } else {
                initialDate = (Date) args.getSerializable("date");
                minDate = (Date) args.getSerializable("min_date");
                maxDate = (Date) args.getSerializable("max_date");
            }

            // Use the initial date as the default date in the picker
            Calendar c = new GregorianCalendar();
            c.setTime(initialDate);
            int year = c.get(Calendar.YEAR);
            int month = c.get(Calendar.MONTH);
            int day = c.get(Calendar.DAY_OF_MONTH);

            // Create a new instance of DatePickerDialog and return it
            DatePickerDialog dialog = new DatePickerDialog(getActivity(), this, year, month, day);
            if (minDate != null) dialog.getDatePicker().setMinDate(minDate.getTime());
            if (maxDate != null) dialog.getDatePicker().setMaxDate(maxDate.getTime());

            return dialog;
        }

        @Override
        public void onStart() {
            super.onStart();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ((DatePickerDialog) getDialog()).getButton(DatePickerDialog.BUTTON_POSITIVE).setAutoSizeTextTypeUniformWithConfiguration(14, 15, 1, TypedValue.COMPLEX_UNIT_SP);
                ((DatePickerDialog) getDialog()).getButton(DatePickerDialog.BUTTON_NEGATIVE).setAutoSizeTextTypeUniformWithConfiguration(14, 15, 1, TypedValue.COMPLEX_UNIT_SP);
            }
        }

        public void onDateSet(DatePicker view, int year, int month, int day) {
            if (mOnDateSetListener != null) {
                mOnDateSetListener.onDateSet(view, year, month, day);
            }
        }
    }
}
