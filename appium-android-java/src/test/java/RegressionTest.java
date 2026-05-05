/*
 * Copyright 2026 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Collections;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Cookie;

public class RegressionTest {

  private AndroidDriver driver;

  @BeforeEach
  public void setUp() throws MalformedURLException {
    // Configure UiAutomator2Options for Appium to automate Chrome on an Android emulator
    UiAutomator2Options options = new UiAutomator2Options()
        .setPlatformName("Android")
        .setDeviceName("Android Emulator")
        .setAutomationName("UiAutomator2")
        .withBrowserName("Chrome")
        .setNoReset(true)
        .setUiautomator2ServerInstallTimeout(java.time.Duration.ofMillis(60000));

    // Initialize AndroidDriver, connecting to the Appium server (usually http://127.0.0.1:4723)
    driver = new AndroidDriver(new URL("http://127.0.0.1:4723"), options);
    driver.manage().timeouts().pageLoadTimeout(java.time.Duration.ofSeconds(60));
    driver.manage().timeouts().implicitlyWait(java.time.Duration.ofSeconds(30));
  }

  @AfterEach
  public void tearDown() {
    if (driver != null) {
      driver.quit();
    }
  }

  @Test
  public void verifySetup_shouldBeAbleToNavigateToGoogleCom() {
    // Navigate to a URL
    driver.get("https://www.google.com");
    // Assert that the navigation was successful
    assertEquals("Google", driver.getTitle());
  }

  /**
   * Reproduces bug 482402922: Network.clearBrowserCookies does not clear cookies on Chrome for Android.
   * 
   * Steps:
   * 1. Navigate to google.com.
   * 2. Set a test cookie.
   * 3. Verify the cookie is present.
   * 4. Clear all cookies (this should trigger the CDP command Network.clearBrowserCookies when using ChromeDriver).
   * 5. Verify the cookie is gone.
   * 
   * Expected result: The cookie should be null after clearing.
   * Actual result (if bug exists): The cookie remains present, and assertNull fails.
   */
  @Test
  public void ISSUE_REPRODUCTION() {
    // 1. Navigate to a page
    driver.get("https://www.google.com");

    // 2. Set a cookie
    Cookie cookie = new Cookie("repro_cookie", "repro_value");
    driver.manage().addCookie(cookie);

    // 3. Verify the cookie is set
    Cookie retrievedCookie = driver.manage().getCookieNamed("repro_cookie");
    assertNotNull(retrievedCookie, "Cookie should be set before clearing");

    // 4. Clear browser cookies.
    // driver.manage().deleteAllCookies() in ChromeDriver is implemented via CDP Network.clearBrowserCookies.
    // Bug 482402922 reports that this command fails on Android despite returning success.
    driver.manage().deleteAllCookies();

    // 5. Verify the cookie is GONE
    Cookie afterClearCookie = driver.manage().getCookieNamed("repro_cookie");
    
    // If the bug exists, afterClearCookie will NOT be null, causing this assertion to fail.
    assertNull(afterClearCookie, "Cookie should be cleared after deleteAllCookies()");
  }
}
