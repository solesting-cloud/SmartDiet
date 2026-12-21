package com.spesasmart.app.data

object SeedData {

    fun defaultSupermarkets(): List<SupermarketEntity> = listOf(
        SupermarketEntity(
            name = "Esselunga",
            accentHex = "#F59E0B",
            priceMultiplier = 1.00,
            isDefault = true,
            notes = "Riferimento base GDO (stime indicative, aggiorna con scontrini)"
        ),
        SupermarketEntity(
            name = "Coop",
            accentHex = "#EF4444",
            priceMultiplier = 1.02,
            notes = "Stima iniziale ~+2% rispetto alla base"
        ),
        SupermarketEntity(
            name = "Conad",
            accentHex = "#3B82F6",
            priceMultiplier = 1.03,
            notes = "Stima iniziale ~+3% rispetto alla base"
        ),
        SupermarketEntity(
            name = "Lidl",
            accentHex = "#2563EB",
            priceMultiplier = 0.89,
            notes = "Discount — stima iniziale ~-11% rispetto alla base"
        ),
        SupermarketEntity(
            name = "Eurospin",
            accentHex = "#10B981",
            priceMultiplier = 0.86,
            notes = "Discount — stima iniziale ~-14% rispetto alla base"
        )
    )

    fun defaultHousehold(): List<HouseholdMemberEntity> = listOf(
        HouseholdMemberEntity(
            name = "Persona 1",
            isChild = false,
            portionFactor = 1.0,
            dietType = DietTypes.OMNIVORE,
            allergensCsv = "",
            dislikedFoodsCsv = ""
        ),
        HouseholdMemberEntity(
            name = "Persona 2",
            isChild = false,
            portionFactor = 1.0,
            dietType = DietTypes.OMNIVORE,
            allergensCsv = "",
            dislikedFoodsCsv = ""
        )
    )

    private fun ing(
        name: String,
        aisle: String,
        unit: String,
        basePrice: Double,
        allergens: String = ""
    ) = IngredientEntity(
        name = name,
        normalizedKey = normalizeIngredientKey(name),
        aisle = aisle,
        defaultUnit = unit,
        basePricePerUnit = basePrice,
        allergensCsv = allergens
    )

    fun defaultIngredients(): List<IngredientEntity> = listOf(
        // Ortofrutta
        ing("Pomodorini", Aisles.PRODUCE, "g", 0.0045),
        ing("Pomodori maturi", Aisles.PRODUCE, "g", 0.0032),
        ing("Zucchine", Aisles.PRODUCE, "g", 0.0028),
        ing("Melanzane", Aisles.PRODUCE, "g", 0.0029),
        ing("Peperoni", Aisles.PRODUCE, "g", 0.0036),
        ing("Cipolle", Aisles.PRODUCE, "pz", 0.30),
        ing("Cipolla rossa", Aisles.PRODUCE, "pz", 0.35),
        ing("Aglio", Aisles.PRODUCE, "spicchi", 0.08),
        ing("Patate", Aisles.PRODUCE, "g", 0.0018),
        ing("Carote", Aisles.PRODUCE, "g", 0.0020),
        ing("Sedano", Aisles.PRODUCE, "g", 0.0028, "sedano"),
        ing("Spinaci freschi", Aisles.PRODUCE, "g", 0.0065),
        ing("Funghi champignon", Aisles.PRODUCE, "g", 0.0055),
        ing("Zucca", Aisles.PRODUCE, "g", 0.0026),
        ing("Broccoli", Aisles.PRODUCE, "g", 0.0035),
        ing("Basilico fresco", Aisles.PRODUCE, "mazzo", 1.20),
        ing("Prezzemolo", Aisles.PRODUCE, "mazzo", 0.90),
        ing("Limone", Aisles.PRODUCE, "pz", 0.45),
        ing("Avocado", Aisles.PRODUCE, "pz", 1.50),
        ing("Insalata mista", Aisles.PRODUCE, "g", 0.0080),
        ing("Cetrioli", Aisles.PRODUCE, "pz", 0.55),
        ing("Rucola", Aisles.PRODUCE, "g", 0.0110),
        ing("Rosmarino", Aisles.PRODUCE, "rametti", 0.25),
        ing("Zenzero fresco", Aisles.PRODUCE, "g", 0.0080),
        ing("Peperoncino", Aisles.PRODUCE, "pz", 0.20),

        // Carne e Pesce
        ing("Petto di pollo", Aisles.MEAT_FISH, "g", 0.0115),
        ing("Sovracosce di pollo", Aisles.MEAT_FISH, "g", 0.0072),
        ing("Carne macinata bovina", Aisles.MEAT_FISH, "g", 0.0125),
        ing("Spezzatino di vitello", Aisles.MEAT_FISH, "g", 0.0155),
        ing("Fettine di lonza", Aisles.MEAT_FISH, "g", 0.0105),
        ing("Filetto di salmone", Aisles.MEAT_FISH, "g", 0.0220, "pesce"),
        ing("Filetto di merluzzo", Aisles.MEAT_FISH, "g", 0.0145, "pesce"),
        ing("Filetto di orata", Aisles.MEAT_FISH, "g", 0.0195, "pesce"),
        ing("Tonno in scatola", Aisles.PANTRY, "lattina", 1.45, "pesce"),

        // Latticini e Uova
        ing("Uova", Aisles.DAIRY, "pz", 0.34, "uova"),
        ing("Pecorino romano", Aisles.DAIRY, "g", 0.0220, "lattosio"),
        ing("Parmigiano reggiano", Aisles.DAIRY, "g", 0.0210, "lattosio"),
        ing("Mozzarella", Aisles.DAIRY, "g", 0.0095, "lattosio"),
        ing("Ricotta", Aisles.DAIRY, "g", 0.0065, "lattosio"),
        ing("Yogurt greco", Aisles.DAIRY, "g", 0.0060, "lattosio"),
        ing("Latte", Aisles.DAIRY, "ml", 0.0016, "lattosio"),
        ing("Burro", Aisles.DAIRY, "g", 0.0110, "lattosio"),
        ing("Feta", Aisles.DAIRY, "g", 0.0140, "lattosio"),
        ing("Tofu", Aisles.DAIRY, "g", 0.0095, "soia"),
        ing("Hummus", Aisles.DAIRY, "g", 0.0115, "sesamo"),

        // Pasta, Riso e Pane
        ing("Spaghetti", Aisles.PASTA_BAKERY, "g", 0.0022, "glutine"),
        ing("Penne rigate", Aisles.PASTA_BAKERY, "g", 0.0021, "glutine"),
        ing("Rigatoni", Aisles.PASTA_BAKERY, "g", 0.0022, "glutine"),
        ing("Trofie", Aisles.PASTA_BAKERY, "g", 0.0038, "glutine"),
        ing("Gnocchi di patate", Aisles.PASTA_BAKERY, "g", 0.0036, "glutine"),
        ing("Pasta corta", Aisles.PASTA_BAKERY, "g", 0.0021, "glutine"),
        ing("Riso carnaroli", Aisles.PASTA_BAKERY, "g", 0.0044),
        ing("Riso basmati", Aisles.PASTA_BAKERY, "g", 0.0039),
        ing("Farro perlato", Aisles.PASTA_BAKERY, "g", 0.0045, "glutine"),
        ing("Cous cous", Aisles.PASTA_BAKERY, "g", 0.0035, "glutine"),
        ing("Tortillas", Aisles.PASTA_BAKERY, "pz", 0.45, "glutine"),
        ing("Piadine", Aisles.PASTA_BAKERY, "pz", 0.55, "glutine"),
        ing("Pane casereccio", Aisles.PASTA_BAKERY, "g", 0.0038, "glutine"),
        ing("Pangrattato", Aisles.PASTA_BAKERY, "g", 0.0032, "glutine"),
        ing("Farina 00", Aisles.PASTA_BAKERY, "g", 0.0014, "glutine"),

        // Dispensa e Conserve
        ing("Passata di pomodoro", Aisles.PANTRY, "g", 0.0022),
        ing("Pomodori pelati", Aisles.PANTRY, "g", 0.0024),
        ing("Ceci in scatola", Aisles.PANTRY, "g", 0.0028),
        ing("Fagioli borlotti", Aisles.PANTRY, "g", 0.0028),
        ing("Lenticchie rosse", Aisles.PANTRY, "g", 0.0042),
        ing("Lenticchie secche", Aisles.PANTRY, "g", 0.0035),
        ing("Legumi misti secchi", Aisles.PANTRY, "g", 0.0040),
        ing("Latte di cocco", Aisles.PANTRY, "ml", 0.0055),
        ing("Pesto alla genovese", Aisles.PANTRY, "g", 0.0155, "lattosio,frutta a guscio"),
        ing("Olive nere", Aisles.PANTRY, "g", 0.0085),
        ing("Capperi", Aisles.PANTRY, "g", 0.0160),
        ing("Olio extravergine d'oliva", Aisles.PANTRY, "ml", 0.0110),
        ing("Salsa di soia", Aisles.PANTRY, "ml", 0.0095, "soia,glutine"),
        ing("Miele", Aisles.PANTRY, "g", 0.0120),
        ing("Brodo vegetale", Aisles.PANTRY, "ml", 0.0018, "sedano"),
        ing("Vino bianco", Aisles.OTHER, "ml", 0.0045),
        ing("Curry in polvere", Aisles.PANTRY, "g", 0.0450),
        ing("Cumino", Aisles.PANTRY, "g", 0.0400),
        ing("Paprika dolce", Aisles.PANTRY, "g", 0.0400),
        ing("Pepe nero", Aisles.PANTRY, "g", 0.0500),
        ing("Origano", Aisles.PANTRY, "g", 0.0450),
        ing("Semi di sesamo", Aisles.PANTRY, "g", 0.0150, "sesamo"),

        // Surgelati
        ing("Piselli surgelati", Aisles.FROZEN, "g", 0.0036),
        ing("Verdure per minestrone", Aisles.FROZEN, "g", 0.0034, "sedano")
    )

    private fun r(
        title: String,
        cuisine: String,
        mealType: String,
        minutes: Int,
        appliance: String,
        dietTags: String,
        allergens: String,
        ingredients: List<RecipeIngredient>,
        steps: List<RecipeStep>
    ) = RecipeEntity(
        title = title,
        cuisine = cuisine,
        mealType = mealType,
        prepMinutes = minutes,
        appliance = appliance,
        servingsBase = 2,
        dietTagsCsv = dietTags,
        allergensCsv = allergens,
        ingredientsJson = ingredients.toJson(),
        stepsJson = steps.stepsToJson()
    )

    private fun ri(name: String, qty: Double, unit: String, aisle: String, opt: Boolean = false) =
        RecipeIngredient(name, qty, unit, aisle, opt)

    private fun st(text: String, timerMin: Int = 0) = RecipeStep(text, timerMin)

    fun defaultRecipes(): List<RecipeEntity> = listOf(
        r("Cacio e pepe", "Italiana", "TUTTI", 20, "Fornelli",
            "Vegetariano", "glutine,lattosio",
            listOf(
                ri("Spaghetti", 200.0, "g", Aisles.PASTA_BAKERY),
                ri("Pecorino romano", 100.0, "g", Aisles.DAIRY),
                ri("Pepe nero", 4.0, "g", Aisles.PANTRY)
            ),
            listOf(
                st("Porta a bollore acqua leggermente salata e cuoci gli spaghetti.", 9),
                st("Tosta il pepe nero macinato fresco in padella a fuoco dolce.", 1),
                st("Crea una crema con pecorino grattugiato e poca acqua di cottura tiepida."),
                st("Scola la pasta al dente in padella e manteca fuori dal fuoco.")
            )
        ),
        r("Pasta tonno e pomodoro", "Italiana", "TUTTI", 20, "Fornelli",
            "Pescetariano,Senza lattosio", "glutine,pesce",
            listOf(
                ri("Penne rigate", 200.0, "g", Aisles.PASTA_BAKERY),
                ri("Tonno in scatola", 2.0, "lattina", Aisles.PANTRY),
                ri("Passata di pomodoro", 300.0, "g", Aisles.PANTRY),
                ri("Aglio", 1.0, "spicchi", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 15.0, "ml", Aisles.PANTRY),
                ri("Prezzemolo", 0.25, "mazzo", Aisles.PRODUCE, true)
            ),
            listOf(
                st("Imbiondisci l'aglio in olio e versa la passata di pomodoro.", 10),
                st("Lessa le penne in acqua salata.", 10),
                st("Unisci il tonno sgocciolato al sugo negli ultimi minuti e salta la pasta.", 2)
            )
        ),
        r("Pasta alla norma", "Italiana", "CENA", 30, "Fornelli",
            "Vegetariano", "glutine,lattosio",
            listOf(
                ri("Rigatoni", 200.0, "g", Aisles.PASTA_BAKERY),
                ri("Melanzane", 350.0, "g", Aisles.PRODUCE),
                ri("Passata di pomodoro", 350.0, "g", Aisles.PANTRY),
                ri("Ricotta", 100.0, "g", Aisles.DAIRY),
                ri("Basilico fresco", 0.5, "mazzo", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 25.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Cuoci le melanzane a cubetti in padella con un filo d'olio finché dorate.", 12),
                st("Prepara il sugo con passata di pomodoro e basilico.", 10),
                st("Lessa i rigatoni e condiscili con sugo, melanzane e ricotta.", 10)
            )
        ),
        r("Pasta e fagioli", "Italiana", "CENA", 30, "Fornelli",
            "Vegetariano,Vegano,Senza lattosio", "glutine,sedano",
            listOf(
                ri("Pasta corta", 150.0, "g", Aisles.PASTA_BAKERY),
                ri("Fagioli borlotti", 400.0, "g", Aisles.PANTRY),
                ri("Passata di pomodoro", 200.0, "g", Aisles.PANTRY),
                ri("Carote", 100.0, "g", Aisles.PRODUCE),
                ri("Sedano", 60.0, "g", Aisles.PRODUCE),
                ri("Cipolle", 0.5, "pz", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 20.0, "ml", Aisles.PANTRY),
                ri("Rosmarino", 1.0, "rametti", Aisles.PRODUCE, true)
            ),
            listOf(
                st("Prepara il soffritto di cipolla, carota e sedano con olio e rosmarino.", 6),
                st("Aggiungi i fagioli, la passata e acqua calda; cuoci dolcemente.", 12),
                st("Frulla una parte per renderla cremosa, versa la pasta e porta a cottura.", 10)
            )
        ),
        r("Risotto ai funghi", "Italiana", "CENA", 35, "Fornelli",
            "Vegetariano,Senza glutine", "lattosio,sedano",
            listOf(
                ri("Riso carnaroli", 180.0, "g", Aisles.PASTA_BAKERY),
                ri("Funghi champignon", 300.0, "g", Aisles.PRODUCE),
                ri("Brodo vegetale", 700.0, "ml", Aisles.PANTRY),
                ri("Cipolle", 0.5, "pz", Aisles.PRODUCE),
                ri("Burro", 25.0, "g", Aisles.DAIRY),
                ri("Parmigiano reggiano", 40.0, "g", Aisles.DAIRY),
                ri("Vino bianco", 60.0, "ml", Aisles.OTHER, true)
            ),
            listOf(
                st("Rosola cipolla tritata e funghi affettati in padella.", 6),
                st("Tosta il riso 2 minuti e sfuma col vino bianco.", 2),
                st("Aggiungi brodo caldo poco alla volta mescolando.", 18),
                st("Spegni e manteca con burro e parmigiano.")
            )
        ),
        r("Gnocchi alla sorrentina", "Italiana", "CENA", 25, "Forno",
            "Vegetariano", "glutine,lattosio",
            listOf(
                ri("Gnocchi di patate", 500.0, "g", Aisles.PASTA_BAKERY),
                ri("Passata di pomodoro", 350.0, "g", Aisles.PANTRY),
                ri("Mozzarella", 200.0, "g", Aisles.DAIRY),
                ri("Parmigiano reggiano", 40.0, "g", Aisles.DAIRY),
                ri("Basilico fresco", 0.5, "mazzo", Aisles.PRODUCE)
            ),
            listOf(
                st("Scalda la passata con olio e basilico.", 10),
                st("Cuoci gli gnocchi finché affiorano.", 3),
                st("Mescola con sugo e mozzarella in teglia e gratina a 200°C.", 10)
            )
        ),
        r("Trofie pesto e patate", "Italiana", "TUTTI", 25, "Fornelli",
            "Vegetariano", "glutine,lattosio,frutta a guscio",
            listOf(
                ri("Trofie", 200.0, "g", Aisles.PASTA_BAKERY),
                ri("Pesto alla genovese", 90.0, "g", Aisles.PANTRY),
                ri("Patate", 200.0, "g", Aisles.PRODUCE)
            ),
            listOf(
                st("Lessa le patate a cubetti piccoli in acqua salata.", 8),
                st("Aggiungi le trofie nella stessa pentola.", 10),
                st("Scola tenendo poca acqua e manteca col pesto fuori dal fuoco.")
            )
        ),
        r("Bolognese di lenticchie", "Italiana", "CENA", 35, "Fornelli",
            "Vegetariano,Vegano,Senza lattosio", "glutine,sedano",
            listOf(
                ri("Spaghetti", 200.0, "g", Aisles.PASTA_BAKERY),
                ri("Lenticchie rosse", 140.0, "g", Aisles.PANTRY),
                ri("Passata di pomodoro", 350.0, "g", Aisles.PANTRY),
                ri("Carote", 100.0, "g", Aisles.PRODUCE),
                ri("Sedano", 50.0, "g", Aisles.PRODUCE),
                ri("Cipolle", 0.5, "pz", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 15.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Soffriggi cipolla, carota e sedano tritati finemente.", 5),
                st("Aggiungi lenticchie rosse sciacquate, passata e 200 ml acqua.", 20),
                st("Lessa gli spaghetti e servi col ragù caldo.", 9)
            )
        ),
        r("Spaghetti aglio, olio e peperoncino", "Italiana", "TUTTI", 15, "Fornelli",
            "Vegetariano,Vegano,Senza lattosio", "glutine",
            listOf(
                ri("Spaghetti", 200.0, "g", Aisles.PASTA_BAKERY),
                ri("Aglio", 2.0, "spicchi", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 30.0, "ml", Aisles.PANTRY),
                ri("Peperoncino", 1.0, "pz", Aisles.PRODUCE),
                ri("Prezzemolo", 0.25, "mazzo", Aisles.PRODUCE, true)
            ),
            listOf(
                st("Lessa gli spaghetti in acqua salata.", 9),
                st("Scalda delicatamente olio, aglio affettato e peperoncino.", 4),
                st("Salta la pasta al dente con acqua di cottura e prezzemolo.")
            )
        ),
        r("Penne all'arrabbiata", "Italiana", "TUTTI", 20, "Fornelli",
            "Vegetariano,Vegano,Senza lattosio", "glutine",
            listOf(
                ri("Penne rigate", 200.0, "g", Aisles.PASTA_BAKERY),
                ri("Pomodori pelati", 350.0, "g", Aisles.PANTRY),
                ri("Aglio", 1.0, "spicchi", Aisles.PRODUCE),
                ri("Peperoncino", 1.0, "pz", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 20.0, "ml", Aisles.PANTRY),
                ri("Prezzemolo", 0.25, "mazzo", Aisles.PRODUCE, true)
            ),
            listOf(
                st("Soffriggi aglio e peperoncino in olio e unisci i pomodori pelati.", 12),
                st("Lessa le penne al dente e saltale nel sugo.", 10)
            )
        ),
        r("Pollo alla cacciatora", "Italiana", "CENA", 45, "Fornelli",
            "Senza glutine,Senza lattosio", "sedano",
            listOf(
                ri("Sovracosce di pollo", 500.0, "g", Aisles.MEAT_FISH),
                ri("Pomodori pelati", 300.0, "g", Aisles.PANTRY),
                ri("Carote", 80.0, "g", Aisles.PRODUCE),
                ri("Sedano", 50.0, "g", Aisles.PRODUCE),
                ri("Cipolle", 0.5, "pz", Aisles.PRODUCE),
                ri("Olive nere", 50.0, "g", Aisles.PANTRY),
                ri("Vino bianco", 80.0, "ml", Aisles.OTHER, true),
                ri("Rosmarino", 1.0, "rametti", Aisles.PRODUCE)
            ),
            listOf(
                st("Rosola le sovracosce di pollo su entrambi i lati.", 10),
                st("Sfuma col vino bianco e aggiungi odori e rosmarino.", 5),
                st("Unisci pomodori e olive; copri e cuoci a fiamma dolce.", 30)
            )
        ),
        r("Petto di pollo al limone", "Italiana", "TUTTI", 20, "Fornelli",
            "Senza lattosio", "glutine",
            listOf(
                ri("Petto di pollo", 320.0, "g", Aisles.MEAT_FISH),
                ri("Limone", 1.0, "pz", Aisles.PRODUCE),
                ri("Farina 00", 25.0, "g", Aisles.PASTA_BAKERY),
                ri("Olio extravergine d'oliva", 20.0, "ml", Aisles.PANTRY),
                ri("Insalata mista", 120.0, "g", Aisles.PRODUCE)
            ),
            listOf(
                st("Infarina leggermente le fettine di pollo."),
                st("Cuoci in padella con olio 3 minuti per lato.", 6),
                st("Sfuma con succo di limone e poca acqua per creare la cremina.", 3)
            )
        ),
        r("Pollo e patate al forno", "Italiana", "CENA", 45, "Forno",
            "Senza glutine,Senza lattosio", "",
            listOf(
                ri("Sovracosce di pollo", 500.0, "g", Aisles.MEAT_FISH),
                ri("Patate", 450.0, "g", Aisles.PRODUCE),
                ri("Rosmarino", 2.0, "rametti", Aisles.PRODUCE),
                ri("Aglio", 2.0, "spicchi", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 25.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Preriscalda il forno a 200°C e taglia le patate a spicchi."),
                st("Condisci pollo e patate con olio, sale, aglio e rosmarino."),
                st("Cuoci in forno fino a doratura croccante.", 40)
            )
        ),
        r("Pollo tikka masala", "Indiana", "CENA", 40, "Fornelli",
            "Senza glutine", "lattosio",
            listOf(
                ri("Petto di pollo", 350.0, "g", Aisles.MEAT_FISH),
                ri("Riso basmati", 160.0, "g", Aisles.PASTA_BAKERY),
                ri("Yogurt greco", 120.0, "g", Aisles.DAIRY),
                ri("Passata di pomodoro", 250.0, "g", Aisles.PANTRY),
                ri("Cipolle", 1.0, "pz", Aisles.PRODUCE),
                ri("Curry in polvere", 8.0, "g", Aisles.PANTRY),
                ri("Zenzero fresco", 10.0, "g", Aisles.PRODUCE)
            ),
            listOf(
                st("Taglia il pollo a bocconcini e marinalo con metà yogurt e curry.", 10),
                st("Cuoci cipolla e zenzero, aggiungi passata e spezie.", 10),
                st("Unisci il pollo e cuoci dolcemente; lessa il riso basmati.", 15)
            )
        ),
        r("Fajitas di pollo", "Messicana", "CENA", 25, "Fornelli",
            "Senza lattosio", "glutine",
            listOf(
                ri("Petto di pollo", 320.0, "g", Aisles.MEAT_FISH),
                ri("Peperoni", 300.0, "g", Aisles.PRODUCE),
                ri("Cipolla rossa", 1.0, "pz", Aisles.PRODUCE),
                ri("Tortillas", 4.0, "pz", Aisles.PASTA_BAKERY),
                ri("Paprika dolce", 6.0, "g", Aisles.PANTRY),
                ri("Cumino", 3.0, "g", Aisles.PANTRY),
                ri("Limone", 0.5, "pz", Aisles.PRODUCE)
            ),
            listOf(
                st("Taglia a striscioline pollo, peperoni e cipolla rossa."),
                st("Condisci con paprika, cumino e limone e salta a fuoco vivace.", 12),
                st("Scalda le tortillas e farciscile.", 2)
            )
        ),
        r("Scaloppine ai funghi", "Italiana", "CENA", 25, "Fornelli",
            "Senza lattosio", "glutine",
            listOf(
                ri("Fettine di lonza", 320.0, "g", Aisles.MEAT_FISH),
                ri("Funghi champignon", 250.0, "g", Aisles.PRODUCE),
                ri("Farina 00", 20.0, "g", Aisles.PASTA_BAKERY),
                ri("Prezzemolo", 0.25, "mazzo", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 20.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Trifola i funghi affettati in padella con olio e aglio.", 8),
                st("Infarina le fettine e cuocile 3 minuti per lato.", 6),
                st("Unisci carne e funghi con poca acqua calda.", 3)
            )
        ),
        r("Spezzatino con piselli", "Italiana", "CENA", 50, "Pentola a pressione",
            "Senza glutine,Senza lattosio", "sedano",
            listOf(
                ri("Spezzatino di vitello", 420.0, "g", Aisles.MEAT_FISH),
                ri("Piselli surgelati", 220.0, "g", Aisles.FROZEN),
                ri("Passata di pomodoro", 200.0, "g", Aisles.PANTRY),
                ri("Carote", 100.0, "g", Aisles.PRODUCE),
                ri("Cipolle", 1.0, "pz", Aisles.PRODUCE),
                ri("Sedano", 40.0, "g", Aisles.PRODUCE)
            ),
            listOf(
                st("Rosola la carne con il soffritto in pentola a pressione.", 7),
                st("Aggiungi passata e acqua, chiudi e cuoci dal fischio.", 25),
                st("Sfiatata la pentola, aggiungi i piselli e insaporisci.", 8)
            )
        ),
        r("Orata al forno con pomodorini", "Italiana", "CENA", 30, "Forno",
            "Pescetariano,Senza glutine,Senza lattosio", "pesce",
            listOf(
                ri("Filetto di orata", 340.0, "g", Aisles.MEAT_FISH),
                ri("Pomodorini", 250.0, "g", Aisles.PRODUCE),
                ri("Olive nere", 50.0, "g", Aisles.PANTRY),
                ri("Capperi", 15.0, "g", Aisles.PANTRY),
                ri("Origano", 3.0, "g", Aisles.PANTRY),
                ri("Olio extravergine d'oliva", 20.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Disponi orata, pomodorini, olive e capperi in teglia."),
                st("Condisci con olio e origano e inforna a 190°C.", 20)
            )
        ),
        r("Salmone in friggitrice ad aria", "Internazionale", "CENA", 18, "Friggitrice ad aria",
            "Pescetariano,Senza glutine,Senza lattosio", "pesce",
            listOf(
                ri("Filetto di salmone", 320.0, "g", Aisles.MEAT_FISH),
                ri("Zucchine", 250.0, "g", Aisles.PRODUCE),
                ri("Limone", 0.5, "pz", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 15.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Condisci il salmone con olio e scorza di limone; zucchine a bastoncini."),
                st("Cuoci in friggitrice ad aria a 190°C.", 12)
            )
        ),
        r("Merluzzo in umido con olive", "Mediterranea", "CENA", 25, "Fornelli",
            "Pescetariano,Senza glutine,Senza lattosio", "pesce",
            listOf(
                ri("Filetto di merluzzo", 350.0, "g", Aisles.MEAT_FISH),
                ri("Pomodorini", 250.0, "g", Aisles.PRODUCE),
                ri("Olive nere", 50.0, "g", Aisles.PANTRY),
                ri("Capperi", 10.0, "g", Aisles.PANTRY),
                ri("Aglio", 1.0, "spicchi", Aisles.PRODUCE),
                ri("Prezzemolo", 0.25, "mazzo", Aisles.PRODUCE)
            ),
            listOf(
                st("Cuoci pomodorini, aglio, olive e capperi in padella coperta.", 8),
                st("Adagia il merluzzo nel sugo e cuoci coperto a fuoco dolce.", 12)
            )
        ),
        r("Frittata di zucchine e cipolle", "Italiana", "TUTTI", 20, "Fornelli",
            "Vegetariano,Senza glutine", "uova,lattosio",
            listOf(
                ri("Uova", 5.0, "pz", Aisles.DAIRY),
                ri("Zucchine", 300.0, "g", Aisles.PRODUCE),
                ri("Cipolle", 0.5, "pz", Aisles.PRODUCE),
                ri("Parmigiano reggiano", 30.0, "g", Aisles.DAIRY),
                ri("Olio extravergine d'oliva", 15.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Cuoci zucchine a rondelle e cipolla in padella.", 8),
                st("Sbatti le uova con parmigiano e sale, versale sulle verdure.", 6),
                st("Gira la frittata con un coperchio e completa.", 4)
            )
        ),
        r("Tortilla di patate", "Spagnola", "CENA", 30, "Fornelli",
            "Vegetariano,Senza glutine,Senza lattosio", "uova",
            listOf(
                ri("Patate", 400.0, "g", Aisles.PRODUCE),
                ri("Uova", 5.0, "pz", Aisles.DAIRY),
                ri("Cipolle", 1.0, "pz", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 30.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Affetta patate e cipolle sottili e cuoci coperto in padella.", 15),
                st("Incorpora alle uova sbattute e lascia riposare 3 minuti."),
                st("Cuoci la tortilla 5 minuti per lato.", 10)
            )
        ),
        r("Shakshuka con ceci", "Mediterranea", "CENA", 25, "Fornelli",
            "Vegetariano,Senza glutine,Senza lattosio", "uova",
            listOf(
                ri("Uova", 4.0, "pz", Aisles.DAIRY),
                ri("Ceci in scatola", 240.0, "g", Aisles.PANTRY),
                ri("Pomodori pelati", 350.0, "g", Aisles.PANTRY),
                ri("Peperoni", 180.0, "g", Aisles.PRODUCE),
                ri("Cipolle", 0.5, "pz", Aisles.PRODUCE),
                ri("Cumino", 3.0, "g", Aisles.PANTRY),
                ri("Paprika dolce", 4.0, "g", Aisles.PANTRY)
            ),
            listOf(
                st("Soffriggi cipolla e peperone con cumino e paprika.", 7),
                st("Aggiungi pomodori e ceci e lascia restringere.", 8),
                st("Rompi le uova nel sugo e cuoci col coperchio.", 7)
            )
        ),
        r("Curry thai di ceci e cocco", "Asiatica", "CENA", 25, "Fornelli",
            "Vegetariano,Vegano,Senza glutine,Senza lattosio", "",
            listOf(
                ri("Ceci in scatola", 400.0, "g", Aisles.PANTRY),
                ri("Latte di cocco", 250.0, "ml", Aisles.PANTRY),
                ri("Riso basmati", 160.0, "g", Aisles.PASTA_BAKERY),
                ri("Spinaci freschi", 120.0, "g", Aisles.PRODUCE),
                ri("Cipolle", 0.5, "pz", Aisles.PRODUCE),
                ri("Curry in polvere", 8.0, "g", Aisles.PANTRY),
                ri("Zenzero fresco", 10.0, "g", Aisles.PRODUCE)
            ),
            listOf(
                st("Cuoci il riso basmati in acqua salata.", 12),
                st("Rosola cipolla, zenzero e curry, poi aggiungi ceci e latte di cocco.", 10),
                st("Unisci gli spinaci a fine cottura.", 2)
            )
        ),
        r("Zuppa di legumi e farro", "Italiana", "CENA", 40, "Fornelli",
            "Vegetariano,Vegano,Senza lattosio", "glutine,sedano",
            listOf(
                ri("Legumi misti secchi", 180.0, "g", Aisles.PANTRY),
                ri("Farro perlato", 120.0, "g", Aisles.PASTA_BAKERY),
                ri("Carote", 100.0, "g", Aisles.PRODUCE),
                ri("Sedano", 60.0, "g", Aisles.PRODUCE),
                ri("Cipolle", 0.5, "pz", Aisles.PRODUCE),
                ri("Brodo vegetale", 900.0, "ml", Aisles.PANTRY),
                ri("Rosmarino", 1.0, "rametti", Aisles.PRODUCE)
            ),
            listOf(
                st("Soffriggi sedano, carota e cipolla.", 6),
                st("Aggiungi legumi sciacquati, farro, brodo e rosmarino.", 30)
            )
        ),
        r("Vellutata di zucca", "Italiana", "CENA", 30, "Fornelli",
            "Vegetariano,Vegano,Senza glutine,Senza lattosio", "sedano",
            listOf(
                ri("Zucca", 550.0, "g", Aisles.PRODUCE),
                ri("Patate", 200.0, "g", Aisles.PRODUCE),
                ri("Cipolle", 0.5, "pz", Aisles.PRODUCE),
                ri("Brodo vegetale", 600.0, "ml", Aisles.PANTRY),
                ri("Olio extravergine d'oliva", 20.0, "ml", Aisles.PANTRY),
                ri("Rosmarino", 1.0, "rametti", Aisles.PRODUCE, true)
            ),
            listOf(
                st("Taglia zucca e patate a cubetti e insaporisci con cipolla.", 5),
                st("Copri con brodo e cuoci finché morbide.", 20),
                st("Frulla fine e servi con olio a crudo.")
            )
        ),
        r("Insalata di farro mediterranea", "Mediterranea", "PRANZO", 25, "Fornelli",
            "Vegetariano", "glutine,lattosio",
            listOf(
                ri("Farro perlato", 180.0, "g", Aisles.PASTA_BAKERY),
                ri("Pomodorini", 200.0, "g", Aisles.PRODUCE),
                ri("Cetrioli", 1.0, "pz", Aisles.PRODUCE),
                ri("Feta", 120.0, "g", Aisles.DAIRY),
                ri("Olive nere", 50.0, "g", Aisles.PANTRY),
                ri("Origano", 3.0, "g", Aisles.PANTRY)
            ),
            listOf(
                st("Lessa il farro perlato e raffreddalo.", 18),
                st("Unisci pomodorini, cetrioli, olive, feta, origano e olio.")
            )
        ),
        r("Caprese con pane tostato", "Italiana", "PRANZO", 10, "Fornelli",
            "Vegetariano", "glutine,lattosio",
            listOf(
                ri("Mozzarella", 250.0, "g", Aisles.DAIRY),
                ri("Pomodori maturi", 350.0, "g", Aisles.PRODUCE),
                ri("Pane casereccio", 160.0, "g", Aisles.PASTA_BAKERY),
                ri("Basilico fresco", 0.5, "mazzo", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 20.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Tosta il pane su una piastra calda.", 3),
                st("Alterna pomodoro e mozzarella, condisci con basilico e olio.")
            )
        ),
        r("Cous cous verdure e tofu", "Internazionale", "TUTTI", 20, "Fornelli",
            "Vegetariano,Vegano,Senza lattosio", "glutine,soia",
            listOf(
                ri("Cous cous", 160.0, "g", Aisles.PASTA_BAKERY),
                ri("Tofu", 200.0, "g", Aisles.DAIRY),
                ri("Zucchine", 200.0, "g", Aisles.PRODUCE),
                ri("Carote", 120.0, "g", Aisles.PRODUCE),
                ri("Salsa di soia", 25.0, "ml", Aisles.PANTRY),
                ri("Olio extravergine d'oliva", 15.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Idrata il cous cous con uguale volume di acqua bollente salata.", 5),
                st("Salta tofu e verdure sfumando con salsa di soia.", 10),
                st("Sgrana il cous cous e mescola col condimento.")
            )
        ),
        r("Parmigiana leggera in forno", "Italiana", "CENA", 45, "Forno",
            "Vegetariano,Senza glutine", "lattosio",
            listOf(
                ri("Melanzane", 500.0, "g", Aisles.PRODUCE),
                ri("Passata di pomodoro", 350.0, "g", Aisles.PANTRY),
                ri("Mozzarella", 200.0, "g", Aisles.DAIRY),
                ri("Parmigiano reggiano", 50.0, "g", Aisles.DAIRY),
                ri("Basilico fresco", 0.5, "mazzo", Aisles.PRODUCE)
            ),
            listOf(
                st("Griglia o inforna le melanzane a fette sottili.", 12),
                st("Componi gli strati con passata, mozzarella, basilico e parmigiano."),
                st("Cuoci in forno a 190°C.", 25)
            )
        ),
        r("Polpette ricotta e spinaci", "Italiana", "CENA", 30, "Forno",
            "Vegetariano", "glutine,lattosio,uova",
            listOf(
                ri("Ricotta", 250.0, "g", Aisles.DAIRY),
                ri("Spinaci freschi", 200.0, "g", Aisles.PRODUCE),
                ri("Uova", 1.0, "pz", Aisles.DAIRY),
                ri("Parmigiano reggiano", 50.0, "g", Aisles.DAIRY),
                ri("Pangrattato", 60.0, "g", Aisles.PASTA_BAKERY)
            ),
            listOf(
                st("Appassisci gli spinaci in padella e strizzali bene.", 4),
                st("Amalgama ricotta, spinaci, uovo, parmigiano e pangrattato."),
                st("Forma le polpette e inforna a 190°C.", 20)
            )
        ),
        r("Uova al pomodoro", "Italiana", "TUTTI", 15, "Fornelli",
            "Vegetariano,Senza glutine,Senza lattosio", "uova",
            listOf(
                ri("Uova", 4.0, "pz", Aisles.DAIRY),
                ri("Passata di pomodoro", 350.0, "g", Aisles.PANTRY),
                ri("Aglio", 1.0, "spicchi", Aisles.PRODUCE),
                ri("Origano", 3.0, "g", Aisles.PANTRY),
                ri("Olio extravergine d'oliva", 15.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Fai restringere la passata con aglio, olio e origano.", 7),
                st("Aggiungi le uova intere, copri e cuoci finché rassodate.", 6)
            )
        ),
        r("Piadina hummus e verdure", "Mediterranea", "PRANZO", 12, "Fornelli",
            "Vegetariano,Vegano,Senza lattosio", "glutine,sesamo",
            listOf(
                ri("Piadine", 2.0, "pz", Aisles.PASTA_BAKERY),
                ri("Hummus", 120.0, "g", Aisles.DAIRY),
                ri("Rucola", 60.0, "g", Aisles.PRODUCE),
                ri("Pomodorini", 150.0, "g", Aisles.PRODUCE),
                ri("Avocado", 1.0, "pz", Aisles.PRODUCE, true)
            ),
            listOf(
                st("Scalda leggermente le piadine in padella asciutta.", 2),
                st("Spalma hummus e farcisci con rucola, pomodorini e avocado.")
            )
        ),
        r("Minestrone della casa", "Italiana", "CENA", 35, "Fornelli",
            "Vegetariano,Vegano,Senza glutine,Senza lattosio", "sedano",
            listOf(
                ri("Verdure per minestrone", 500.0, "g", Aisles.FROZEN),
                ri("Patate", 200.0, "g", Aisles.PRODUCE),
                ri("Brodo vegetale", 900.0, "ml", Aisles.PANTRY),
                ri("Fagioli borlotti", 200.0, "g", Aisles.PANTRY),
                ri("Olio extravergine d'oliva", 20.0, "ml", Aisles.PANTRY)
            ),
            listOf(
                st("Porta a bollore verdure, patate a dadini e brodo.", 25),
                st("Aggiungi fagioli e completa con olio a crudo.", 5)
            )
        ),
        r("Bowl pollo teriyaki e riso", "Asiatica", "CENA", 25, "Fornelli",
            "Senza lattosio", "soia,glutine,sesamo",
            listOf(
                ri("Petto di pollo", 320.0, "g", Aisles.MEAT_FISH),
                ri("Riso basmati", 160.0, "g", Aisles.PASTA_BAKERY),
                ri("Broccoli", 220.0, "g", Aisles.PRODUCE),
                ri("Salsa di soia", 35.0, "ml", Aisles.PANTRY),
                ri("Miele", 20.0, "g", Aisles.PANTRY),
                ri("Semi di sesamo", 8.0, "g", Aisles.PANTRY, true)
            ),
            listOf(
                st("Cuoci riso basmati e broccoli a vapore o sbollentati.", 12),
                st("Rosola il pollo a cubetti in padella.", 7),
                st("Glassa con salsa di soia e miele e aggiungi sesamo.", 2)
            )
        ),
        r("Patate e broccoli croccanti (Air Fryer)", "Italiana", "PRANZO", 22, "Friggitrice ad aria",
            "Vegetariano,Vegano,Senza glutine,Senza lattosio", "",
            listOf(
                ri("Patate", 380.0, "g", Aisles.PRODUCE),
                ri("Broccoli", 260.0, "g", Aisles.PRODUCE),
                ri("Olio extravergine d'oliva", 20.0, "ml", Aisles.PANTRY),
                ri("Paprika dolce", 4.0, "g", Aisles.PANTRY),
                ri("Aglio", 1.0, "spicchi", Aisles.PRODUCE)
            ),
            listOf(
                st("Condisci patate a dadini e broccoli con olio, sale e paprika."),
                st("Cuoci in friggitrice ad aria a 195°C mescolando a metà.", 18)
            )
        )
    )
}
