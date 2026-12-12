package com.universite.gestion.cucumber;

import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Exercice 4.5.2 : Page Object de la page d'accueil.
 * Les localisateurs (By.id...) et les actions sont regroupés ici :
 * si la page change, on ne corrige qu'un seul fichier.
 */
public class HomePage {

    private static final By CHAMP_NOM = By.id("nom");
    private static final By CHAMP_EMAIL = By.id("email");
    private static final By BOUTON_AJOUTER = By.id("ajouter");
    private static final By MESSAGE = By.id("message");
    private static final By ETUDIANTS_AFFICHES = By.cssSelector("#liste .etudiant");

    private final WebDriver driver;
    private final String baseUrl;

    public HomePage(WebDriver driver, String baseUrl) {
        this.driver = driver;
        this.baseUrl = baseUrl;
    }

    public void ouvrir() {
        driver.get(baseUrl);
    }

    public void recharger() {
        driver.navigate().refresh();
    }

    public void ajouter(String nom, String email) {
        saisir(CHAMP_NOM, nom);
        saisir(CHAMP_EMAIL, email);
        driver.findElement(BOUTON_AJOUTER).click();
    }

    public List<String> noms() {
        return driver.findElements(ETUDIANTS_AFFICHES).stream()
                .map(WebElement::getText)
                .toList();
    }

    public String message() {
        return driver.findElement(MESSAGE).getText();
    }

    private void saisir(By champ, String valeur) {
        if (!valeur.isEmpty()) {
            driver.findElement(champ).sendKeys(valeur);
        }
    }
}
