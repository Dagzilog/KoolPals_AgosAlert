# AgosAlert_SoftwareEngineering
AgosAlert WeatherForecast Dashboard app/programm made from Java SwingFx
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
>> [] **Find better API other than open metro and also kept in mind how the DB process will progress**
### First Log 27/10/2026

> Created the modeled structure differentiate the folders from client > will handle user logic, model > handle dashboard manipulation, 
repository > will handle database connection and some api connections as well, service > handles the authentication of accounts and api data
lastly the ui > will handle the structure or the programs GUI. While the app configures the main program. 

1. **Progress** :  I was able to program atleast the structure of it but im struggling to configure the api side especially the weather live view
i dont think open metro is cut into these or maybe im coding wrong in terms of fetching the proper live feed and what data should i implement. 
lastly i just need to now focus on centering the weather forcast from metro manila to malabon other than that this structure is already finnished interms of 30% level
 
**Log 1.2 04/11/26** I will now push the changes that has been made... added create acc and login acc the only thing to add now is maybe delete acc for admins but yep thats that...


major note for this progress - almost all of the data are only precast- or already set soo.... reason: couldnt get a proper api