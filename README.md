# Bobablastic ordering app (Java Swing)

A pickup and delivery ordering app for the Bobablastic boba truck, with a customer side and a staff (business) side. It looks and behaves like a website: a home page with featured drinks on an orbit carousel and a screen of drinks that tilts flat as you scroll, a sticky top bar, mouse wheel scrolling and hover effects.

## How to run

You need Java 11 or newer (any JDK).

**Command line**

```
cd src
javac *.java
java Main
```

**IntelliJ IDEA**: File > Open, pick the `Bobablastic` folder, mark `src` as Sources Root if it isn't already, then run `Main`. The app finds `src/Data` on its own.

**VS Code**: open the `Bobablastic` folder with the Java extension pack installed and press Run above `main` in `Main.java`.

## Try it

* Ordering needs no account. Press **Order**, pick a location, add items, then give a name and phone number at checkout. Choose pickup or delivery, a time, a tip, and card or cash (paid when you get it).
* Staff side: scroll to the bottom of the home page, press **Staff side** and enter the passcode `boba2016`.
* Corn Sticks starts at 0 stock so you can see the out-of-stock alert. Set it back up from Menu & stock.
* To start fresh, empty `orders.txt`, `reviews.txt` and `messages.txt` in `src/Data`. Keep `menu.txt` and `stock.txt`.

## Where each requirement lives

| Requirement | Where |
|---|---|
| Store finder | `StoresPanel` searches `StoreList` (58 `Store` objects from `Images/map/stores.txt`); `StoreMap` draws the map; "Order here" picks that location for the menu and checkout |
| Web map | `MapTiles` downloads OpenFreeMap data (needs internet, no key, kept in the temp folder), `VectorData` reads it, and it is painted in the Positron style; without it `StoreMap` draws the streets itself |
| Store phone numbers | `Store.getPhone()`: a made-up 555-01xx number for each location (reserved for fiction, so it rings nobody), shown on the store card, menu, checkout, receipt and contact page; `StoreBanner` draws the location card |
| Ordering without an account | `BobaApp.order` opens the location picker or `CheckoutPanel`, which asks for name, phone, pickup or delivery, time, note, tip and payment type |
| CardLayout with all panels | `BobaApp` (`CardLayout cards`, `JPanel container`, `cards.show(container, name)`) |
| Web-style scrolling and hover | `BasePanel` (`MouseWheelListener`, `MouseMotionListener`) |
| Scroll-driven 3D tilt and entrance animations | `TiltShowcase` (tilt), `BasePanel.reveal` / `appear` (rise and fade), spring scrolling in `BasePanel.step` |
| Featured drinks carousel | `OrbitCarousel` (arrows, arrow keys, or click a side drink) |
| Custom button from Rectangle + MouseListener | `BobaButton`, with subclasses `ChipButton` and `LinkButton` (overriding `draw`) |
| Custom text input with KeyListener | `TextBox`, `PasswordBox` (overrides `getShownText`) |
| MouseListener / KeyListener in each panel | every `*Panel` class `implements MouseListener, KeyListener` |
| FileWriter try-with-resources | `FileHelper.writeLines` (all saving goes through it) |
| Inheritance | `MenuItem` > `Drink`, `FoodItem`; `Fulfillment` > `PickupFulfillment`, `DeliveryFulfillment`; `BasePanel` > `CustomerPanel`/`BusinessPanel` > screens (the home page is a `CustomerPanel`); `BobaButton` > `ChipButton`, `LinkButton`; `TextBox` > `PasswordBox` |
| Encapsulation | private fields with getters/setters in every model class |
| Overloading | constructors of `CartItem`, `Drink`, `FoodItem`, `BobaButton`, `TextBox`, `Review`; `MenuItem.getUnitPrice()` and `getUnitPrice(flavors)`; `BobaButton.contains(x, y)` and `contains(Point)` |
| Overriding | `getTypeCode`, `getMenuNote`, `getUnitPrice`, `toFileLine`, `draw`, `getFee`, `onShow`, `onHide`, `drawScreen`, `drawOverlay`, `paint`, `addNotify`, `toString` |
| PriorityQueue + Comparable | `OrderManager`, `Order.compareTo` (see below) |
| TreeMap of reviews, highest first | `ReviewManager` (`TreeMap<Integer, ArrayList<Review>>` with `Collections.reverseOrder()`) |
| Circular linked list of mini drinks | `MiniDrink` (each node has `next`, the last points back to the first), built and walked in `TiltShowcase` |
| javax.swing.Timer inside the welcome screen | `WelcomePanel` implements `ActionListener`; positions update inside paint. `BasePanel` has a second short-lived timer for scroll easing |
| SHA-256 password hashing | `PasswordUtil.hashPassword`, used by the staff passcode screen `LoginPanel` |
| Flavor photo preview | `FlavorPreview` |
| Sales analytics from orders.txt | `SalesAnalytics`, shown in `SalesPanel` |

### How orders are prioritized (`Order.compareTo`)

Orders are first come, first served, but each one gets a boost of a few minutes:

* up to 5 minutes for the order total (a $60 order gets the full 5),
* 0.75 minutes for each item under 4 (a 1-item order gets 2.25), since small orders are quick to finish,
* minus 1 minute for orders of 8 or more items, so one huge order doesn't hold up several quick ones.

The queue sorts by `minute placed - boost`, and ties go to the lower order number. Because the boost is fixed when the order is placed, the order of the queue never changes on its own.

### Why each collection was picked

* `ArrayList` for the menu, cart and order history: they're read by index while drawing and mostly added to at the end.
* `HashMap` for menu lookup by name: constant-time lookup when subtracting stock.
* Plain arrays for fixed lists (menu sections, toppings, tip rates).
* `PriorityQueue` for open orders and `TreeMap` for reviews, as required.
* No `LinkedList` or `Set`: nothing in the app removes from the middle of a long list or needs duplicate checks that a map doesn't already cover.

## Data files (`src/Data`)

| File | Holds |
|---|---|
| `menu.txt` | every item, its section, price, description, ingredients, allergens, photo, limited-edition flag and flavor rules |
| `stock.txt` | `item name|count` |
| `orders.txt` | every order with name, phone, store number, time and note, pickup/delivery, address, fee, subtotal, tax, tip, total and each item's options |
| `store_menus.txt` (optional) | items a store does not sell, one `storeNumber|Item Name` per line, for example `19|Churros` |
| `messages.txt` | contact page messages: `time|name|email|message`, read on the staff Messages screen |
| `reviews.txt` | rating, text and the staff reply |

All of them are read when the app starts and rewritten whenever something changes.

## Images (`src/Images`)

All product photos and the logo were downloaded from the Bobablastic Texas pickup-order site. `src/Images/SOURCES.txt` lists the source URL for every file.

## Fonts (`src/Fonts`)

Figtree, under the SIL Open Font License (`OFL.txt`), from https://github.com/erikdkennedy/figtree

## Things to check before you submit

* **Course notes.** The notes weren't available to me, so I built to the rules as written. These classes or methods may not be in your notes, and each one is easy to swap out: `HashMap`, `Collections.reverseOrder()`, `Scanner` (for reading files), `SimpleDateFormat`, `GradientPaint`, `BasicStroke`, `Polygon`, `Graphics2D.rotate`/`AffineTransform` (spinning mini drinks), `ImageIO.read(getClass().getResource(...))`, `FontMetrics`, `MouseWheelListener`, `MouseMotionListener`, `Font.createFont`, `Path2D`, `Area`, `AlphaComposite`, `Cursor`.
* **"AI" flavor images.** A Java program that only uses course concepts can't call an image-generating AI model, and every flavor combination would need its own image. So `FlavorPreview` recolors the real menu photo pixel by pixel: it finds the drink inside the cup, keeps the photo's shading, boba pearls and ice, and blends in the flavor's color (two flavors become a layered drink, top and bottom). It's still the real photo and isn't animated.
* **Menu text I filled in.** The Bobablastic site lists names and prices but no allergens, no topping list, and no descriptions for some drinks. I wrote the allergen lists, the ingredients, the topping options (one included), the end of the Blended Tea flavor list (the site cuts it off after Passion Fruit), and the descriptions for Earth Milk Tea, the Butterfly drinks, the Frappés, Cookie & Vanilla, Creamsicle and Ice Cream Float. Treat these as placeholders.
* **Tax and fees.** Tax is 8.25% (Texas state plus local). Delivery is a flat $4.99 with a 35 to 45 minute estimate.
