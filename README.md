# LabelLens — know what's in your food

Look up a packaged food by name or barcode and LabelLens shows a **health score built from the product's real label**.
It flags harmful additives and ingredients (with sources), warns about your allergies, and suggests healthier
alternatives in the same category.

The project has two parts:

- **Backend**: a REST API built with **Node.js, Express and MongoDB** (TypeScript)
- **Frontend**: a desktop app built with **Java and JavaFX** only (no web view, no other UI or JSON library)

---

## Features

- **Search and barcode lookup**: search by name (sort by lower sugar, lower sodium, more protein, more fibre, less processed) or type the barcode digits.
- **Real product data**: looked up on [Open Food Facts](https://world.openfoodfacts.org) and cached in MongoDB, with a built-in catalog as a fallback.
- **Health score (0–100)**: 60% Nutri-Score 2023 nutrition quality, 20% NOVA processing level, 20% ingredient & additive safety. Every point is explained in the "Score breakdown" tab.
- **Ingredient check**: each additive (INS / E-number) and ingredient of concern is matched against EFSA, WHO, IARC and FDA evaluations.
- **Personal profile**: allergies (red / amber / green alerts), diets, goals and health conditions.
- **Healthier alternatives**, **favourites** and **history**.
- **Dietitians**: a dietitian-style verdict for every product, and a portal where registered dietitians write reviews.
- **Add a missing product**: the server reads label photos (Gemini), matches the name on Open Food Facts or searches the web, then the user checks the details and saves.
- **AI food-scientist analysis** (optional, needs a Gemini API key).

---

## Project structure

```text
├── server/                     # BACKEND (Express API)
│   ├── index.ts                # Starts the server (npm run dev / npm start)
│   ├── app.ts                  # Express app setup
│   ├── db.ts                   # MongoDB connection (falls back to in-memory storage)
│   ├── routes/api.ts           # All /api endpoints
│   ├── middleware/auth.ts      # JWT login tokens
│   ├── models/                 # MongoDB models: User, Product, DietitianReview
│   ├── services/
│   │   ├── openFoodFacts.ts        # Product lookup, search, alternatives
│   │   ├── nutritionAnalyzer.ts    # Health score (Nutri-Score + NOVA + additives)
│   │   ├── ingredientAnalyzer.ts   # Finds additives / ingredients of concern in a label
│   │   ├── productContribution.ts  # "Add a product" pipeline + Gemini helpers
│   │   ├── allergenEngine.ts       # Allergy alerts
│   │   ├── personalizedWarnings.ts # Warnings for diets, goals and health conditions
│   │   └── dietitianOpinion.ts     # Dietitian-style verdict (AI or rule-based)
│   └── data/
│       ├── additiveRisks.ts    # Additive & ingredient risk knowledge base (with sources)
│       ├── regions.ts          # Shopping regions (India, US, UK, ...)
│       └── catalog/            # Built-in demo catalog (fallback only)
│
├── javafx-client/              # FRONTEND (JavaFX desktop app)
│   ├── pom.xml                 # Maven build; JavaFX is the only dependency
│   └── src/main/
│       ├── java/com/labellens/fx/
│       │   ├── LabelLensApp.java   # JavaFX Application (entry point)
│       │   ├── Launcher.java       # Plain main() for running from an IDE
│       │   ├── json/               # Hand-written JSON parser/writer
│       │   ├── api/                # ApiClient (one method per endpoint), Session, ApiException
│       │   ├── model/              # Product, User, UserProfile, NutritionAnalysis, DietitianReview, ...
│       │   └── ui/                 # MainWindow, screens (views), dialogs, reusable components
│       └── resources/com/labellens/fx/styles.css   # JavaFX CSS theme
│
├── .env.example                # Template for environment variables
├── package.json                # Backend dependencies and scripts
└── tsconfig.json
```

---

## Running the project

### Requirements

- **Node.js 20+** for the backend
- **JDK 17+** and **Maven** for the JavaFX app (or IntelliJ IDEA / Eclipse / VS Code, which include Maven)

### 1. Start the backend

```bash
npm install
cp .env.example .env     # then fill in your values (see below)
npm run dev              # API at http://localhost:3000/api
```

| Script | What it does |
| --- | --- |
| `npm run dev` | Start the API and restart it when a file changes |
| `npm start` | Start the API |
| `npm run typecheck` | Check TypeScript types |

### 2. Start the JavaFX app

```bash
cd javafx-client
mvn javafx:run
```

In an IDE, open `javafx-client/pom.xml` as a Maven project and run `com.labellens.fx.Launcher`.

The app connects to `http://localhost:3000` by default. If the backend runs on another port or machine, click
**Server settings** in the sidebar (the address is remembered).

### Environment variables

| Variable | Required | Purpose |
| --- | --- | --- |
| `MONGODB_URI` | Recommended | MongoDB Atlas connection string. Without it, data is kept in memory and lost on restart. |
| `JWT_SECRET` | **Yes in production** | Long random string used to sign login tokens. |
| `GEMINI_API_KEY` | Optional | Enables AI analysis, AI dietitian opinion, label-photo reading and AI web lookup. Get one at [aistudio.google.com/apikey](https://aistudio.google.com/apikey). |
| `GEMINI_MODEL` | Optional | Override the Gemini model (default `gemini-3.5-flash-lite`). |
| `PORT` | Optional | Server port (default `3000`). |

---

## The JavaFX app

| Screen | What it does |
| --- | --- |
| Search & scan | Search by name with sort filters, or type a barcode. If a barcode isn't found, offers to add it. |
| Product details | Score badge, allergy banner, personal alerts, and tabs: Overview, Score breakdown, Ingredients check, Nutrition, Healthier alternatives, Dietitian, AI analysis |
| Sign in / Create account | Shopper or dietitian accounts; the login is remembered between runs |
| Favourites, History | Saved and recently viewed products |
| My profile | Allergies, diets, goals, health conditions, shopping region |
| Add a product | Look up a missing product (with optional label photos), check the details, save |
| Dietitian portal | Write, edit and delete reviews (dietitian accounts only) |

Live camera scanning is not included: JavaFX has no camera or barcode decoder built in, so barcodes are typed in.

### How it works

- `ApiClient` sends HTTP requests with Java's built-in `java.net.http.HttpClient` and adds the JWT token to each request.
- Responses are parsed by our own JSON classes (`Json`, `JsonObject`, `JsonArray`) into model objects via `fromJson` factory methods.
- API calls run on a background thread pool (`javafx.concurrent.Task`), so the window never freezes while waiting.
- The token, region and server address are saved with `java.util.prefs.Preferences`.

### OOP concepts used

- **Inheritance & abstraction**: `View` is the abstract base class of every screen. `SavedItemsView` is abstract, with
  `FavoritesView` and `HistoryView` as subclasses. `AuthDialog` and `SettingsDialog` extend `Dialog`; `ProductCard` extends `HBox`.
- **Polymorphism**: `MainWindow` shows any `View` through the same `getRoot()`, `getTitle()` and `onShow()` methods.
  Each `SavedItemsView` subclass overrides `load()`, `noteFor()` and `actionsFor()`.
- **Encapsulation**: model classes expose getters only, and `ApiClient` hides all HTTP and JSON details from the screens.
- **Singleton**: `ApiClient` and `Session` each have one shared instance.
- **Records**: immutable value types such as `ScorePillar`, `IngredientFinding` and `DietitianReview`.
- **Exception handling**: `ApiException` carries the HTTP status, e.g. 404 for "product not found" or 401 for an expired login.

---

## API endpoints

All endpoints are under `/api`. 🔒 = needs a login token (`Authorization: Bearer <token>`).

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/health` | Server and database status |
| POST | `/auth/register`, `/auth/login` | Create an account / sign in; returns a JWT token |
| GET | `/auth/me` 🔒 | Current user |
| PUT | `/user/profile` 🔒 | Update allergies, diets, goals, conditions, region |
| GET, POST | `/user/history` 🔒 | Viewed products |
| GET, POST | `/user/favorites` 🔒 | Favourites |
| DELETE | `/user/favorites/:barcode` 🔒 | Remove a favourite |
| GET | `/products/barcode/:barcode` | Product by barcode |
| GET | `/products/search?q=&filter=` | Search products |
| GET | `/products/:barcode/alternatives` | Healthier alternatives |
| POST | `/products/contribute/lookup` | Find details for a missing product |
| POST | `/products/contribute` | Save a missing product |
| POST | `/ai/dietitian-opinion` | Dietitian-style verdict |
| POST | `/ai/deep-insights` | AI food-scientist analysis |
| GET | `/products/:barcode/reviews` | Dietitian reviews of a product |
| GET, POST | `/dietitian/reviews` 🔒 | A dietitian's own reviews / save a review |
| DELETE | `/dietitian/reviews/:barcode` 🔒 | Delete a review |

Product endpoints also accept `?region=` (e.g. `IN`, `US`, `GB`) and personalise the result when a token is sent.

---

## How the health score works

| Part | Weight | Based on |
| --- | --- | --- |
| Nutrition quality | 60% | Official **Nutri-Score 2023** algorithm on the per-100 g nutrition table (energy, sugars, saturated fat, salt vs. protein, fibre, fruit/veg) |
| Processing level | 20% | **NOVA** group 1–4 (from Open Food Facts, or estimated from the ingredients list) |
| Ingredients & additives | 20% | Each additive / ingredient of concern lowers the score by its risk level (high / moderate / low), using EFSA, WHO, IARC and FDA evaluations |

A product containing a high-concern ingredient (e.g. trans fat, titanium dioxide, nitrites) is capped at 40. Missing label data is treated as neutral and listed in the score breakdown.

Grades: **A** ≥ 80 · **B** ≥ 65 · **C** ≥ 45 · **D** ≥ 30 · **E** < 30.

This app gives general information, not medical advice. Always check the physical pack, especially for allergens.
