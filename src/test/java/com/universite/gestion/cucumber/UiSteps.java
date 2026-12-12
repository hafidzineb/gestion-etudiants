package com.universite.gestion.cucumber;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Soit;
import java.net.URI;
import java.time.Duration;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;

public class UiSteps {

    @Value("${local.server.port}")
    private int port;

    private WebDriver driver;
    private HomePage page;
    private String nomAjoute;

    @Before("@ui or @smoke")
    public void ouvrirLeNavigateur() throws Exception {
        ChromeOptions options = new ChromeOptions();
        if (!"false".equals(System.getProperty("headless"))) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--no-sandbox", "--disable-dev-shm-usage", "--window-size=1280,900");

        // Exercice 4.5.4 : navigateur dans un conteneur selenium/standalone-chrome
        // (ex. -Dselenium.remote=http://localhost:4444), sinon Chrome local.
        String remote = System.getProperty("selenium.remote");
        driver = remote != null
                ? new RemoteWebDriver(URI.create(remote).toURL(), options)
                : new ChromeDriver(options);
        page = new HomePage(driver, baseUrl());
    }

    @After("@ui or @smoke")
    public void fermerLeNavigateur(Scenario scenario) {
        if (driver == null) {
            return;
        }
        if (scenario.isFailed()) {
            byte[] capture = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(capture, "image/png", "capture-echec");
        }
        driver.quit();
    }

    @Soit("je suis sur la page d'accueil")
    public void jeSuisSurLaPageDAccueil() {
        page.ouvrir();
    }

    @Quand("j'ajoute depuis l'interface l'étudiant {string} avec l'email {string}")
    public void jAjouteDepuisLInterface(String nom, String email) {
        page.ajouter(nom, email);
    }

    // Exercice 4.5.3
    @Quand("je recharge la page")
    public void jeRechargeLaPage() {
        page.recharger();
    }

    // Atelier 7 : étapes du smoke test (indépendantes de l'état de la base)
    @Quand("j'ajoute depuis l'interface un étudiant avec un email unique")
    public void jAjouteUnEtudiantUnique() {
        String suffixe = String.valueOf(System.currentTimeMillis());
        nomAjoute = "Smoke " + suffixe;
        page.ajouter(nomAjoute, "smoke" + suffixe + "@univ.ma");
    }

    @Alors("l'étudiant ajouté apparaît dans la liste affichée")
    public void lEtudiantAjouteApparait() {
        lEtudiantApparait(nomAjoute);
    }

    @Alors("l'étudiant {string} apparaît dans la liste affichée")
    public void lEtudiantApparait(String nom) {
        attendre().until(d -> page.noms().stream().anyMatch(texte -> texte.contains(nom)));
    }

    @Alors("le message affiché est {string}")
    public void leMessageAfficheEst(String message) {
        attendre().until(d -> message.equals(page.message()));
    }

    private WebDriverWait attendre() {
        WebDriverWait attente = new WebDriverWait(driver, Duration.ofSeconds(5));
        attente.ignoring(StaleElementReferenceException.class);
        return attente;
    }

    private String baseUrl() {
        String externe = System.getProperty("app.baseUrl");
        return externe != null ? externe : "http://localhost:" + port;
    }
}
