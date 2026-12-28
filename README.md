# Bobablastic Ordering App: README

## 1. Overview and features

Bobablastic is a desktop pickup and delivery ordering app for the Bobablastic boba truck. Customers order without an account. Staff sign in to a password-protected side for their own location.

### Customer features

- **Home page:** a rotating carousel of featured drinks, a display that tilts as you scroll with sliding rows of drinks, and a short explanation of ordering.
- **Store finder:** search by name, city, state or zip code. An animated map flies to the store, with zoom, dragging and grouped pins, plus a backup map without internet.
- **Menu:** sections shown as a photo grid with prices and limited-edition and out-of-stock labels.
- **Item page:** ingredients, allergens, flavor, base, topping and quantity choices, with a color preview of the drink.
- **Checkout:** pickup or delivery, time, note, tip and card or cash, checks for missing details and sold-out items, then a receipt.
- **Reviews, Contact and About:** rate and filter reviews, send a message and read the brand’s story.

### Staff features

| Screen | What staff can do |
| --- | --- |
| Order queue | See ranked open orders, mark them ready or complete, copy a phone number |
| Reviews | Read reviews from highest to lowest rating and reply |
| Menu and stock | Set stock, mark limited editions, add and remove items |
| Sales | View revenue, average order, pickup vs delivery and popular choices |
| Messages | Read messages from the contact page |

### How the order queue decides

Orders are served roughly first come, first served, with a head start:

- Up to 5 minutes for the order total ($60 or more earns the full 5).
- 2.25 minutes for 1 item, 1.5 for 2 items and 0.75 for 3 items.
- Orders of 8 or more items lose 1 minute.

## 2. Why Java

| Reason | Why it matters for this app |
| --- | --- |
| Concurrency | Map pieces download in the background while the app stays responsive |
| Organization | Object-oriented programming lets drinks and food share behavior |
| Desktop tools | Swing and 2D graphics provide windows, buttons and animation |
| Ready-made tools | The standard library covers lists, queues, files, networking and security |
| Reliability | Memory is cleaned up automatically and many mistakes are caught before running |
| Portability | The same program runs on Windows, macOS and Linux with Java |

## 3. Limitations of the old website

| Limitation | New app | Screenshot to add |
| --- | --- | --- |
| Finding the nearest store took tedious navigation | One search box and an interactive map | [Old store list](https://bobablastic.com/allmenus/) |
| The menu was a plain, cluttered list without product photos | Photo grid with section tabs | [Old menu](https://bobablastic.com/texas2/pickup-order/) |
| Flavor rules were buried in descriptions | Labeled choices with a preview | Old item page |
| Real photos appeared only on item pages | Photos appear while browsing | Old menu and item page |
| Facebook groups often reported canceled and lost orders | Each order is saved as soon as it is placed | A real post, names removed |

## 4. How to run the program

You need Java 11 or newer. Unzip the project folder first.

- **Command line:** open a terminal in the `src` folder, run `javac *.java`, then `java Main`.
- **IntelliJ IDEA:** open the project folder, mark `src` as Sources Root and run `Main`.
- **Visual Studio Code:** install the Java extension pack, open the folder, open `Main` and press Run.

Internet is needed only for the detailed live map.

## 5. How to operate the program

### Placing an order

1. Press **Order** on the home page.
2. Search for a store, pick it and open its menu.
3. Choose a section and click an item.
4. Pick flavors, toppings and quantity, then add it to the cart. The first topping is included and each extra one costs $0.75.
5. Press **Order** to check out.
6. Enter your name and a 10-digit phone number.
7. Choose pickup (free, about 10–15 minutes) or delivery ($4.99, about 35–45 minutes, full address required).
8. Choose a time, tip and payment type, then place the order. Sales tax is 8.25%.

### Keyboard and mouse

| Control | Action |
| --- | --- |
| Enter | Go to the first store search match |
| Up / Down | Move through store results or the staff queue |
| Left / Right | Change menu section or featured drink |
| + / − | Change item quantity |
| Esc | Leave an item page or reset the store search |
| Tab | Move to the next box |
| Mouse wheel | Scroll, or zoom over the map |

### Staff side

1. Scroll to the bottom of the home page and press **Staff side**.
2. Enter your store number and that store’s password.
3. Use the top bar to move between screens.
4. Press **Leave staff side** when finished.

Each store sees only its own orders and sales.

## 6. Flowcharts

### Choosing a side

```mermaid
flowchart TD
  A([Open the app]) --> B{Who are you?}
  B -- Customer --> C[Home page]
  C --> D[Order, stores, reviews, contact or about]
  B -- Staff --> E[Sign in]
  E --> F[Order queue, reviews, menu, sales or messages]
```

### Deciding what to make next

```mermaid
flowchart TD
  A([New order]) --> B[Head start for total, up to 5 minutes]
  B --> C{How many items?}
  C -- 1 to 3 --> D[Add 0.75 to 2.25 minutes]
  C -- 4 to 7 --> E[No change]
  C -- 8 or more --> F[Take away 1 minute]
  D --> G[Subtract head start from arrival time]
  E --> G
  F --> G
  G --> H[Join the queue]
  H --> I([Earliest adjusted time is made first])
```

### Placing an order

```mermaid
flowchart TD
  A([Start]) --> B[Find store]
  B --> C[Browse menu]
  C --> D[Customize item]
  D --> E{Add more?}
  E -- Yes --> C
  E -- No --> F[Enter details]
  F --> G{All valid and in stock?}
  G -- No --> H[Fix the problem]
  H --> F
  G -- Yes --> I[Lower stock and save order]
  I --> J([Show receipt])
```

### Handling an order (staff)

```mermaid
flowchart TD
  A([Order appears in queue]) --> B[Make the order]
  B --> C{Mark it ready first?}
  C -- Yes --> D[Mark ready]
  D --> E[Complete and remove]
  C -- No --> E
  E --> F([Order completed])
```

### Staff sign-in

```mermaid
flowchart TD
  A([Enter store number and password]) --> B[Hash the password with SHA-256]
  B --> C{Matches saved hash?}
  C -- Yes --> D([Open order queue])
  C -- No --> E[Show error]
  E --> A
```

### Loading the map

```mermaid
flowchart TD
  A([Pick a store]) --> B{Area already saved?}
  B -- Yes --> C[Read saved pieces]
  B -- No --> D{Internet available?}
  D -- Yes --> E[Download from OpenFreeMap and keep a copy]
  D -- No --> F[Draw the backup map]
  C --> G([Show map])
  E --> G
  F --> G
```

### Loading a text file

```mermaid
flowchart TD
  A([Open file]) --> B{Another line?}
  B -- No --> C([Data ready in memory])
  B -- Yes --> D{Blank or comment?}
  D -- Yes --> B
  D -- No --> E[Split at separators]
  E --> F[Build a record and add to list]
  F --> B
```

### How the parts connect

```mermaid
flowchart TD
  A[Customer screens] --> C[Menu, orders, stores, reviews, messages and sales]
  B[Staff screens] --> C
  C <--> D[(Text files)]
  A --> E[Map]
  E --> F[(OpenFreeMap)]
```

## 7. Text files and how data is brought in

The app uses plain text files instead of a database. Each line is one record, with fields usually separated by the `|` symbol.

| File (in src/Data) | One line holds |
| --- | --- |
| menu.txt | One item: type, section, price, description, ingredients, allergens, photo and choices |
| stock.txt | Item name and count |
| orders.txt | Order number, customer, time, status, pickup or delivery, totals and items |
| reviews.txt | Number, name, rating, time, review and reply |
| messages.txt | Time, name, email and message |
| store\_passwords.txt | Store number and password hash |
| store\_menus.txt (optional) | Store number and an item that store does not sell |

### Loading

1. Open the file and read it one line at a time.
2. Skip blank lines and lines starting with `#`.
3. Split the line at each separator.
4. Turn text into values, such as a price into a number.
5. Build a record and add it to a list in memory.

For example, `Hot Drink|20` in stock.txt becomes the item Hot Drink with a stock of 20. A missing data file is treated as empty, and an unreadable order line is skipped.

### Saving

Changes are written back to the file, which is closed automatically. Separator symbols typed by users are replaced so they cannot break a record. Do not edit these files while the program is running.

## 8. Password hashing

Each store has its own staff password, and the password itself is never saved. The app runs it through SHA-256, which produces a fixed 64-character code called a hash.

- **Creating:** the hash is saved beside the store number.
- **Signing in:** the typed password is hashed and compared with the saved hash. A match grants access.
- **One-way:** this is hashing, not encryption, so there is no key to reverse it.

The hashes are not salted. Adding a salt, using a slower method such as PBKDF2 and limiting sign-in attempts would improve security.

## 9. Citations

### Libraries

Only the Java standard library is used: javax.swing, javax.imageio, java.awt, java.awt.event, java.awt.geom, java.awt.image, java.awt.datatransfer, java.io, java.nio, java.net, java.security, java.text, java.util, java.util.concurrent, java.util.regex, java.util.zip and java.lang.

Oracle. [Java SE 11 API Specification](https://docs.oracle.com/en/java/javase/11/docs/api/).

### Fonts

- The Figtree Project Authors (2022). [Figtree](https://github.com/erikdkennedy/figtree). SIL Open Font License 1.1.
- SansSerif, built into Java, as a fallback.

### Map data, text and graphics

- [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), ODbL
- [OpenFreeMap](https://openfreemap.org) and [OpenMapTiles](https://openmaptiles.org)
- [Natural Earth](https://www.naturalearthdata.com), state outlines, public domain
- [US Census Bureau Geocoder](https://geocoding.geo.census.gov) and [Nominatim](https://nominatim.org)
- Bobablastic [store list](https://bobablastic.com/allmenus/) and [About page](https://bobablastic.com/about)
- Google Gemini Notebook: presentation title slide, map graphic and class diagrams

### Images

Product photos and logo are from [Bobablastic’s Texas pickup-order site](https://bobablastic.com/texas2/pickup-order/), resized to at most 700 px and saved as PNG.

| File | Original |
| --- | --- |
| hot-drink.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/hot-drink.jpg) |
| iced-creamy-tea.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/iced-creamy-tea.jpg) |
| iced-tea.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/iced-tea.jpg) |
| arnold-palmer.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/arnold-palmer.png) |
| brown-sugar-milk-tea.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/brown-sugar-milk-tea.png) |
| earth-milk-tea.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/Earth-Milk-Tea-1.png) |
| butterfly-strawberry-milk.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2025/04/Butterfly-Strawberry-Milk.jpg) |
| butterfly-mango-lemonade.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2025/04/Butterfly-Mango-Lemonade.jpg) |
| blended-tea.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/blended-drink.jpg) |
| mocha-frappe.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2025/04/Mocha-Frappe.jpg) |
| caramel-frappe.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2025/04/Caramel-Frappe.jpg) |
| cookie-vanilla.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2025/04/Cookie-Vanilla.jpg) |
| strawberry-chamoy.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/strawberry-chamoy.png) |
| mango-chamoy.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/mango-chamoy.png) |
| creamsicle.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/creamsicle.png) |
| ice-cream-float.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/ice-cream-float.png) |
| cheesy-dog.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/cheesydog-2.png) |
| chili-cheese-dog.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/chili-cheese-dog.png) |
| cheesy-fries.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/cheesy-fries.png) |
| chili-cheese-fries.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/chili-cheese-fries.png) |
| cheesy-nachos.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/cheesy-nachos.png) |
| chili-cheese-nachos.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/chili-cheese-nachos.png) |
| tofu-poke-bowl.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/tofu-poke-salad.png) |
| tuna-poke-bowl.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/tuna-poke-salad.png) |
| spam-musubi.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/spam-scaled.jpg) |
| corn-sticks.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/corn-sticks.png) |
| avocado-smoothie-bowl.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/avocado-smoothie-bowl.jpeg) |
| strawberry-smoothie-bowl.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/strawberry-smoothie-bowl.jpeg) |
| banana-dippers.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/banana-dippers.png) |
| cheesecake-dippers.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/cheesecake.png) |
| churros.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/churros.jpg) |
| churros-ice-cream.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2025/04/churro-sundae.png) |
| logo.png | [Source](https://bobablastic.com/texas2/wp-content/uploads/sites/110/2024/09/Name-White-2-e1569366709859.png) |
