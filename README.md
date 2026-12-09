# AgosAlert_SoftwareEngineering
AgosAlert WeatherForecast Dashboard app/programm made from Java Swing
## Group 8 CodePals CS3301
### Members:
Daguiso Romel Louis S
Ramos Patrick Emanuel 
Castro Christian Warren
Pacaña Jerico

## Our file structure
AgosAlert_SoftwareEngineering/
│
├── .vscode/
├── agosalertprogram/
│   ├── src/main/java/agosalert/
│   │   ├── client/
│   │   ├── model/
│   │   ├── repository/
│   │   ├── service/
│   │   ├── ui/
│   │   └── App.java
│   ├── target/
│   └── pom.xml
└── README.md
> *Funtions:*
**client/:** Handles client-side logic or communication.
**model/:** Contains data models and entity structures.
**repository/:** Manages data access, database operations, or persistence logic.
**service/:** Houses the core business logic of the application.
**ui/:** Manages the user interface and presentation layers.
**App.java:** The main entry point of the Java application.
**pom.xml:** Maven configuration file managing project dependencies and builds.

## Our To do list: 
> [x] *30% of our program concludes structure, and the main dashboard itself disregarding logins and other functions just a view*
>> [x] **Use Open Weather and Google map API and root if for local host**
> [x] *70% Of our program concludes the aesthethic design the flyout menu the whole scaffold of the program*
>> [] **Create the routing feature as well as give the admin the ability to manipulate reports and notifications as well as configure the map**
### First Log 27/10/2026

> Created the modeled structure differentiate the folders from client > will handle user logic, model > handle dashboard manipulation, 
repository > will handle database connection and some api connections as well, service > handles the authentication of accounts and api data
lastly the ui > will handle the structure or the programs GUI. While the app configures the main program. 

1. **Progress** :  I was able to program atleast the structure of it but im struggling to configure the api side especially the weather live view
i dont think open metro is cut into these or maybe im coding wrong in terms of fetching the proper live feed and what data should i implement. 
lastly i just need to now focus on centering the weather forcast from metro manila to malabon other than that this structure is already finnished interms of 30% level
 
**Log 1.2 04/11/26** I will now push the changes that has been made... added create acc and login acc the only thing to add now is maybe delete acc for admins but yep thats that...


major note for this progress - almost all of the data are only precast- or already set soo.... reason: couldnt get a proper api

**Log 1.3 (redesign + live data)** - Dashboard now uses a weather-based fading gradient, live Open-Meteo data pinned to Brgy. Hulong Duhat (current, next 6 hours, 5-day), auto-refresh every 10 min, and a Google Maps map.
To enable the Google map: set env var `GOOGLE_MAPS_API_KEY` (Maps Static API enabled). Without it the app falls back to OpenStreetMap. Never commit API keys.

**Log 1.4 (flyout + pages)** - Added a gradient flyout menu (hamburger button, slides open over the page, Esc / click outside closes it) with three pages:
- **Home** - the existing dashboard, unchanged. The map card now uses the same weather gradient as the forecast card.
- **Weather** - live conditions, an alert banner (All clear / Yellow advisory / Orange warning / Red alert), an advisory board (rainfall, thunderstorm, wind, heat index, UV), and a 7-day weekly calendar. Click a day for its written report, stats and a 24-hour temperature / rain chart.
- **Map & Navigation** - route planner design (from / to, swap, travel mode, options) and a route preview on the map. **Design only**: the three routes and times are sample data. Real path-finding goes in `MapPage.findRoute()`.
- The admin side (menu bar, `AdminAccountsDialog`, login/register) is untouched.
- Alerts are AgosAlert advisories computed from Open-Meteo data (`service/AlertEngine.java`). They are not official PAGASA warnings.
- New files: `ui/AppShell, FlyoutMenu, WeatherPage, WeekCalendar, HourlyChart, MapPage, AppState, AlertStyle, GlassButton, UiKit`, `model/WeatherAlert`, `service/AlertEngine`. Changed: `DashboardFrame` (content pane), `DashboardPanel` (publishes theme), `MapPanel` (gradient + route preview), `GradientPanel` (corner radius option), `WeatherData` / `WeatherRepository` (7-day data).
- **Log In Re design**
Login, Create Account and Log out now use the glass look on the night-sky gradient
(`ui/AuthKit.java` shared kit, `LoginDialog`, `RegisterDialog`, `LogoutDialog`).
Log out is in the flyout (bottom) and in the menu bar; it returns to the sign-in screen.
Previews are in `previews/`.

**Log 1.5 (cleanup)** - Removed dead code and build output without changing behaviour:
- Deleted unused classes `client/WeatherApiClient`, `web/User` (both empty) and `ui/WeatherView`, plus the methods only they used
  (`WeatherService.getFormattedDashboard`, `WeatherRepository.getTodayWeather`, `WeatherData.withLocation`).
- Removed one unused import / constant, the unused `junit` test dependency, and the committed `target/` folder (Maven regenerates it; keep it out of version control).
-
last commit
