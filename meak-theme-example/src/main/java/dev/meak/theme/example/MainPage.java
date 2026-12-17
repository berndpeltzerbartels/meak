package dev.meak.theme.example;

import dev.meak.Page;
import dev.meak.Title;
import dev.meak.WelcomePage;

@WelcomePage
@Page("/app.html")
public class MainPage {

    @Title
    public String title() {
        return "Contact Manager - MEAK Theme Example";
    }
}
