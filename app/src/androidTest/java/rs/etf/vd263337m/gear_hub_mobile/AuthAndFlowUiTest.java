package rs.etf.vd263337m.gear_hub_mobile;

import android.content.Context;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.ui.auth.LoginActivity;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.clearText;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.not;

/**
 * Espresso UI testovi za završene korisničke tokove:
 * prijava, registracija, katalog i validacija prijave problema.
 */
@RunWith(AndroidJUnit4.class)
public class AuthAndFlowUiTest {

    @Before
    public void resetState() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        DataRepository.getInstance(context).resetToDefaults();
    }

    @Test
    public void login_emptyFields_showsErrorBanner() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.tvLoginErrorBanner)).check(matches(not(isDisplayed())));
            onView(withId(R.id.btnLogin)).perform(scrollTo(), click());
            onView(withId(R.id.tvLoginErrorBanner)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void login_invalidCredentials_showsErrorAndPreservesInputs() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.etUsername)).perform(replaceText("marko.m"), closeSoftKeyboard());
            onView(withId(R.id.etPassword)).perform(replaceText("pogresna"), closeSoftKeyboard());
            onView(withId(R.id.btnLogin)).perform(scrollTo(), click());

            onView(withId(R.id.tvLoginErrorBanner)).check(matches(isDisplayed()));
            onView(withId(R.id.etUsername)).check(matches(withText("marko.m")));
        }
    }

    @Test
    public void login_validCredentials_opensCatalogScreen() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.etUsername)).perform(replaceText("marko.m"), closeSoftKeyboard());
            onView(withId(R.id.etPassword)).perform(replaceText("User123!"), closeSoftKeyboard());
            onView(withId(R.id.btnLogin)).perform(scrollTo(), click());

            onView(withText("Katalog opreme")).check(matches(isDisplayed()));
            onView(withId(R.id.rvEquipment)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void register_validationAndSuccess_returnsToLogin() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.tvGoToRegister)).perform(scrollTo(), click());
            onView(withText("Kreiranje novog naloga")).check(matches(isDisplayed()));

            // Prazna polja
            onView(withId(R.id.btnRegister)).perform(scrollTo(), click());
            onView(withId(R.id.tvRegisterErrorBanner)).check(matches(isDisplayed()));

            // Neispravan email
            onView(withId(R.id.etFirstName)).perform(scrollTo(), replaceText("Luka"), closeSoftKeyboard());
            onView(withId(R.id.etLastName)).perform(scrollTo(), replaceText("Lukić"), closeSoftKeyboard());
            onView(withId(R.id.etPhone)).perform(scrollTo(), replaceText("+381 64 555 444"), closeSoftKeyboard());
            onView(withId(R.id.etEmail)).perform(scrollTo(), replaceText("neispravan"), closeSoftKeyboard());
            onView(withId(R.id.etRegUsername)).perform(scrollTo(), replaceText("luka.l"), closeSoftKeyboard());
            onView(withId(R.id.etRegPassword)).perform(scrollTo(), replaceText("Lozinka123!"), closeSoftKeyboard());
            onView(withId(R.id.btnRegister)).perform(scrollTo(), click());
            onView(withId(R.id.tvRegisterErrorBanner)).check(matches(isDisplayed()));

            // Kratka lozinka
            onView(withId(R.id.etEmail)).perform(scrollTo(), replaceText("ll20260300@student.etf.bg.ac.rs"), closeSoftKeyboard());
            onView(withId(R.id.etRegPassword)).perform(scrollTo(), clearText(), replaceText("123"), closeSoftKeyboard());
            onView(withId(R.id.btnRegister)).perform(scrollTo(), click());
            onView(withId(R.id.tvRegisterErrorBanner)).check(matches(isDisplayed()));

            // Zauzeto korisničko ime
            onView(withId(R.id.etRegPassword)).perform(scrollTo(), replaceText("Lozinka123!"), closeSoftKeyboard());
            onView(withId(R.id.etRegUsername)).perform(scrollTo(), replaceText("marko.m"), closeSoftKeyboard());
            onView(withId(R.id.btnRegister)).perform(scrollTo(), click());
            onView(withId(R.id.tvRegisterErrorBanner)).check(matches(isDisplayed()));

            // Uspešna registracija -> povratak na LoginActivity
            onView(withId(R.id.etRegUsername)).perform(scrollTo(), replaceText("luka.l"), closeSoftKeyboard());
            onView(withId(R.id.btnRegister)).perform(scrollTo(), click());
            onView(withId(R.id.btnLogin)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void reportIssue_emptyDescription_showsValidationError() {
        try (ActivityScenario<LoginActivity> ignored = ActivityScenario.launch(LoginActivity.class)) {
            onView(withId(R.id.etUsername)).perform(replaceText("marko.m"), closeSoftKeyboard());
            onView(withId(R.id.etPassword)).perform(replaceText("User123!"), closeSoftKeyboard());
            onView(withId(R.id.btnLogin)).perform(scrollTo(), click());

            onView(withId(R.id.tabIssue)).perform(click());
            onView(withId(R.id.btnSubmitIssue)).perform(scrollTo(), click());
            onView(withId(R.id.tvIssueErrorBanner)).check(matches(isDisplayed()));
        }
    }
}
