# -*- coding: utf-8 -*-
"""Generates the offline catalog for «МоеМеню» (Magnit-only meal planner).

Outputs JSON files into app/src/main/assets/catalog:
  departments.json, ingredients.json, products.json, recipes.json
The catalog is curated by hand; KBJU, allergens, diet flags and indicative
prices are derived/validated here so the app always gets consistent data.
"""
import json
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app" / "src" / "main" / "assets" / "catalog"

DEPARTMENTS = [
    ("dairy", "Молочная продукция", "🥛"),
    ("meat", "Мясо и птица", "🍗"),
    ("fish", "Рыба и морепродукты", "🐟"),
    ("produce", "Овощи и фрукты", "🥕"),
    ("grocery", "Бакалея и консервы", "🥫"),
    ("bakery", "Хлеб и выпечка", "🍞"),
    ("frozen", "Заморозка", "🧊"),
]
DEPT_IDS = {d[0] for d in DEPARTMENTS}

ALLERGENS = ["nuts", "peanuts", "eggs", "gluten", "soy", "seafood", "fish", "milk"]
DISLIKES = [
    "beef", "bell_pepper", "mushrooms", "spicy", "pork", "tomatoes", "eggplant",
    "avocado", "seafood", "chicken", "broccoli", "turkey", "salmon", "pickles",
    "onion", "fish", "honey", "olives", "corn", "eggs", "pearl_barley", "pumpkin",
    "zucchini", "cabbage",
]
ANIMAL = {"meat", "fish", "seafood", "eggs", "milk", "honey"}
ALLOWED_MEALS = {"breakfast", "lunch", "dinner", "snack"}
ALLOWED_APPLIANCES = {"stove", "oven", "microwave", "multicooker", "blender", "toaster"}

ING = []


def I(iid, name, emoji, unit, dept, price, pack, pack_label, kbju, tags="", piece_g=0,
      old=0, homemade=False, stock_step=0, stock_label="", staple=False):
    ING.append(dict(
        id=iid, name=name, emoji=emoji, unit=unit, department=dept, price=price,
        packSize=pack, packLabel=pack_label, kbju=kbju, pieceG=piece_g,
        tags=[t for t in tags.split() if t], oldPrice=old if old else None,
        homemade=homemade, stockStep=stock_step, stockLabel=stock_label, staple=staple,
    ))


# ------------------------------- DAIRY --------------------------------------
I("milk", "Молоко 3,2%", "🥛", "ml", "dairy", 89, 930, "бутылка 0,93 л", (60, 3.0, 3.2, 4.7), "milk", old=109)
I("kefir", "Кефир 2,5%", "🥛", "ml", "dairy", 79, 900, "бутылка 0,9 л", (50, 2.5, 2.5, 4.0), "milk")
I("sour_cream", "Сметана 15%", "🥣", "ml", "dairy", 129, 300, "стаканчик 300 г", (160, 2.6, 15, 3.2), "milk")
I("cottage_cheese", "Творог 5%", "🧀", "g", "dairy", 149, 300, "упаковка 300 г", (121, 17, 5, 3), "milk")
I("cheese", "Сыр «Российский»", "🧀", "g", "dairy", 279, 200, "упаковка 200 г", (360, 23, 30, 0), "milk", old=329)
I("butter", "Масло сливочное 82,5%", "🧈", "g", "dairy", 199, 180, "упаковка 180 г", (748, 0.5, 82.5, 0.8), "milk", old=229)
I("yogurt", "Йогурт натуральный", "🥣", "g", "dairy", 89, 300, "стаканчик 300 г", (65, 4, 3, 5), "milk")
I("eggs", "Яйца куриные С1", "🥚", "pcs", "dairy", 109, 10, "упаковка 10 шт", (143, 13, 11, 1), "eggs", piece_g=55, old=129)

# -------------------------------- MEAT --------------------------------------
I("chicken_fillet", "Куриное филе", "🍗", "g", "meat", 289, 900, "лоток 900 г", (110, 23, 1.2, 0), "chicken meat", old=349)
I("chicken_thigh", "Куриные бёдра", "🍗", "g", "meat", 219, 900, "лоток 900 г", (185, 16, 13, 0), "chicken meat", old=259)
I("chicken_mince", "Фарш куриный", "🍗", "g", "meat", 199, 500, "лоток 500 г", (143, 17, 8, 0), "chicken meat")
I("minced_meat", "Фарш «Домашний»", "🥩", "g", "meat", 279, 500, "лоток 500 г", (260, 17, 21, 0), "meat pork beef", old=319)
I("pork_neck", "Свиная шея", "🥩", "g", "meat", 329, 700, "лоток 700 г", (330, 16, 29, 0), "pork meat", old=399)
I("beef_pulp", "Говядина (лопатка)", "🥩", "g", "meat", 549, 700, "лоток 700 г", (190, 19, 13, 0), "beef meat")
I("turkey_fillet", "Филе индейки", "🦃", "g", "meat", 399, 700, "лоток 700 г", (104, 19, 2, 0), "turkey meat", old=459)
I("sausages", "Сосиски молочные", "🌭", "g", "meat", 199, 400, "упаковка 400 г", (260, 11, 23, 2), "meat pork", old=229)
I("ham", "Ветчина из индейки", "🥓", "g", "meat", 179, 300, "упаковка 300 г", (130, 17, 7, 1), "meat turkey", old=209)
I("broth_homemade", "Бульон куриный (домашний)", "🍲", "ml", "meat", 149, 1000, "бульон 1 л", (15, 1.5, 0.5, 0.5), "chicken meat",
  homemade=True, stock_step=1000, stock_label="1 л")
I("cutlets_homemade", "Котлеты домашние", "🍖", "g", "meat", 279, 500, "лоток 500 г (4 шт)", (250, 14, 18, 8),
  "meat pork beef gluten eggs", homemade=True, stock_step=500, stock_label="500 г (4 шт)")

# -------------------------------- FISH --------------------------------------
I("pollock", "Филе минтая", "🐟", "g", "fish", 199, 400, "упаковка 400 г", (72, 16, 0.8, 0), "fish")
I("cod", "Филе трески", "🐟", "g", "fish", 259, 300, "упаковка 300 г", (82, 18, 0.6, 0), "fish", old=309)
I("pink_salmon", "Кижуч (стейк свежемороженый)", "🐟", "g", "fish", 699.99, 500, "стейк 500 г", (127, 20, 5.5, 0), "fish salmon")
I("canned_tuna", "Тунец консервированный", "🐟", "g", "fish", 129, 185, "банка 185 г", (96, 22, 1, 0), "fish")
I("shrimp", "Креветки очищенные", "🍤", "g", "fish", 369, 400, "упаковка 400 г", (90, 20, 1, 0), "seafood", old=429)

# ------------------------------ PRODUCE -------------------------------------
I("potato", "Картофель", "🥔", "g", "produce", 39, 1000, "весовой, 1 кг", (77, 2, 0.4, 16))
I("onion", "Лук репчатый", "🧅", "g", "produce", 35, 1000, "весовой, 1 кг", (41, 1.4, 0, 10.4), "onion")
I("carrot", "Морковь", "🥕", "g", "produce", 39, 1000, "весовая, 1 кг", (35, 1.3, 0.1, 7.8))
I("cabbage", "Капуста белокочанная", "🥬", "g", "produce", 35, 1000, "весовая, 1 кг", (25, 1.8, 0.1, 4.7), "cabbage")
I("beetroot", "Свёкла", "🟣", "g", "produce", 39, 1000, "весовая, 1 кг", (43, 1.5, 0.1, 8.8))
I("tomato", "Помидоры", "🍅", "g", "produce", 199, 500, "упаковка 500 г", (20, 1.1, 0.2, 3.7), "tomatoes", old=249)
I("cucumber", "Огурцы свежие", "🥒", "g", "produce", 149, 500, "упаковка 500 г", (15, 0.8, 0.1, 2.8), old=179)
I("bell_pepper", "Перец болгарский", "🫑", "g", "produce", 199, 500, "упаковка 500 г", (27, 1.3, 0.1, 5.3), "bell_pepper")
I("zucchini", "Кабачки", "🥒", "g", "produce", 89, 500, "упаковка 500 г", (17, 0.6, 0.3, 4.6), "zucchini")
I("eggplant", "Баклажаны", "🍆", "g", "produce", 149, 500, "упаковка 500 г", (24, 1.2, 0.1, 5.7), "eggplant")
I("broccoli", "Капуста брокколи", "🥦", "g", "produce", 139, 400, "упаковка 400 г", (34, 2.8, 0.4, 6.6), "broccoli")
I("pumpkin", "Тыква", "🎃", "g", "produce", 49, 1000, "весовая, 1 кг", (22, 1, 0.1, 4.4), "pumpkin")
I("mushrooms", "Шампиньоны", "🍄", "g", "produce", 139, 400, "лоток 400 г", (27, 4.3, 1, 0.1), "mushrooms")
I("garlic", "Чеснок", "🧄", "g", "produce", 39, 100, "упаковка 100 г", (149, 6.5, 0.5, 30))
I("greens", "Зелень свежая (укроп, петрушка)", "🌿", "g", "produce", 59, 100, "пучок 100 г", (40, 3, 0.5, 6.5), old=79)
I("avocado", "Авокадо", "🥑", "pcs", "produce", 99, 1, "1 шт", (160, 2, 14.7, 8.5), "avocado", piece_g=180, old=129)
I("banana", "Бананы", "🍌", "g", "produce", 109, 1000, "весовые, 1 кг", (96, 1.5, 0.2, 21))
I("apple", "Яблоки", "🍎", "g", "produce", 99, 1000, "весовые, 1 кг", (47, 0.4, 0.4, 9.8), old=119)

# ------------------------------- GROCERY ------------------------------------
I("rice", "Рис круглозёрный", "🍚", "g", "grocery", 109, 900, "пакет 900 г", (344, 6.7, 0.7, 78), old=129)
I("buckwheat", "Гречка ядрица", "🌾", "g", "grocery", 89, 900, "пакет 900 г", (343, 12.6, 3.3, 62), old=109)
I("oatmeal", "Овсяные хлопья", "🥣", "g", "grocery", 69, 500, "пакет 500 г", (352, 12.3, 6.2, 59.5), old=89)
I("pearl_barley", "Перловка", "🌾", "g", "grocery", 49, 800, "пакет 800 г", (324, 9.3, 1.1, 73), "pearl_barley")
I("pasta", "Макароны «Рожки»", "🍝", "g", "grocery", 89, 450, "пачка 450 г", (350, 12, 1.5, 70), "gluten", old=109)
I("flour", "Мука пшеничная", "🌾", "g", "grocery", 59, 2000, "пакет 2 кг", (342, 10.3, 1.1, 70), "gluten")
I("sugar", "Сахар-песок", "🍬", "g", "grocery", 79, 1000, "пакет 1 кг", (399, 0, 0, 100))
I("salt", "Соль поваренная", "🧂", "g", "grocery", 19, 1000, "пачка 1 кг", (0, 0, 0, 0))
I("black_pepper", "Перец чёрный молотый", "🧂", "g", "grocery", 59, 50, "пачка 50 г", (255, 10.4, 3.3, 64))
I("veg_oil", "Масло растительное", "🌻", "ml", "grocery", 119, 900, "бутылка 0,9 л", (899, 0, 99.9, 0))
I("tomato_paste", "Томатная паста", "🥫", "g", "grocery", 109, 380, "банка 380 г", (82, 4.1, 0.5, 18.9))
I("canned_tomatoes", "Томаты резаные консервированные", "🥫", "g", "grocery", 119, 400, "банка 400 г", (24, 1.2, 0.2, 4.2), "tomatoes")
I("soy_sauce", "Соевый соус", "🍶", "ml", "grocery", 189, 250, "бутылка 250 мл", (60, 6, 0, 8), "soy gluten")
I("mayonnaise", "Майонез «Провансаль»", "🥣", "g", "grocery", 139, 380, "банка 380 г", (680, 1, 75, 3), "eggs")
I("honey", "Мёд цветочный", "🍯", "g", "grocery", 249, 500, "банка 500 г", (328, 0.8, 0, 80.3), "honey", old=299)
I("walnuts", "Орехи грецкие", "🌰", "g", "grocery", 399, 150, "пакет 150 г", (654, 15, 65, 11), "nuts")
I("olives", "Оливки без косточки", "🫒", "g", "grocery", 189, 250, "банка 250 г", (145, 1, 15, 4), "olives")
I("corn_canned", "Кукуруза сахарная консервированная", "🌽", "g", "grocery", 79, 340, "банка 340 г", (88, 3.2, 1.2, 15), "corn", old=99)
I("beans_canned", "Фасоль красная консервированная", "🫘", "g", "grocery", 89, 400, "банка 400 г", (99, 7.8, 0.5, 14))
I("lentils", "Чечевица зелёная", "🫘", "g", "grocery", 89, 450, "пакет 450 г", (314, 24, 1.5, 40))
I("chickpeas", "Нут", "🫘", "g", "grocery", 109, 450, "пакет 450 г", (364, 19, 6, 61))
I("jam_homemade", "Варенье домашнее", "🍯", "g", "grocery", 149, 500, "банка 500 г", (250, 0.3, 0, 62),
  homemade=True, stock_step=500, stock_label="банка 0,5 л")
I("pickles_homemade", "Огурцы солёные (домашние)", "🥒", "g", "grocery", 159, 1000, "банка 1 л", (16, 0.8, 0.1, 2.5), "pickles",
  homemade=True, stock_step=1000, stock_label="банка 1 л")
I("sauerkraut_homemade", "Капуста квашеная (домашняя)", "🥬", "g", "grocery", 119, 500, "банка 500 г", (23, 1.8, 0.1, 4), "cabbage",
  homemade=True, stock_step=500, stock_label="банка 0,5 л")
I("tomato_sauce_homemade", "Соус томатный домашний", "🥫", "g", "grocery", 119, 350, "баночка 350 г", (60, 1.5, 2, 9), "tomatoes",
  homemade=True, stock_step=500, stock_label="банка 0,5 л")
I("water", "Вода питьевая", "💧", "ml", "grocery", 0, 1000, "из-под крана", (0, 0, 0, 0), staple=True)

# ------------------------------- BAKERY -------------------------------------
I("bread_sliced", "Хлеб белый нарезной", "🍞", "g", "bakery", 49, 350, "половина 350 г", (240, 8, 2.5, 48), "gluten", old=59)
I("bread_borodinsky", "Хлеб «Бородинский»", "🍞", "g", "bakery", 59, 300, "половина 300 г", (207, 6.5, 1.3, 40), "gluten")
I("lavash", "Лаваш тонкий", "🫓", "g", "bakery", 59, 200, "упаковка 200 г", (275, 8.5, 3, 50), "gluten")

# ------------------------------- FROZEN -------------------------------------
I("frozen_veg", "Овощная смесь «Мексика» (заморозка)", "🧊", "g", "frozen", 129, 400, "пакет 400 г", (55, 2.5, 1.5, 7), old=159)
I("frozen_berries", "Ягоды замороженные", "🫐", "g", "frozen", 149, 300, "пакет 300 г", (50, 1, 0.5, 9), old=179)

# ---------------------- NEW INGREDIENTS (1.6 cuisines) ----------------------
I("tortilla", "Тортилья пшеничная", "🌮", "g", "bakery", 119, 300, "упаковка 6 шт (300 г)", (290, 8, 8, 47), "gluten", piece_g=50)
I("feta", "Сыр Фета", "🧀", "g", "dairy", 229, 200, "упаковка 200 г", (264, 14, 21, 4), "milk", old=269)
I("mozzarella", "Сыр Моцарелла", "🧀", "g", "dairy", 249, 200, "упаковка 200 г", (280, 22, 22, 2), "milk")
I("rice_noodles", "Лапша рисовая", "🍜", "g", "grocery", 129, 200, "упаковка 200 г", (350, 7, 1, 80))
I("coconut_milk", "Молоко кокосовое", "🥥", "ml", "grocery", 189, 400, "банка 400 мл", (230, 2, 24, 3))
I("curry_powder", "Приправа Карри", "🍛", "g", "grocery", 79, 50, "упаковка 50 г", (250, 12, 10, 30))
I("ginger", "Имбирь свежий", "🫚", "g", "produce", 99, 100, "упаковка 100 г", (80, 1.8, 0.8, 18))
I("sesame", "Кунжут", "🌾", "g", "grocery", 99, 100, "упаковка 100 г", (573, 17, 49, 23))
I("bulgur", "Булгур", "🍚", "g", "grocery", 99, 450, "упаковка 450 г", (342, 12, 1, 76), "gluten")

ING_BY_ID = {i["id"]: i for i in ING}
ING_INDEX = {i["id"]: n for n, i in enumerate(ING)}
assert len(ING_BY_ID) == len(ING), "duplicate ingredient ids"

# ------------------------------- RECIPES ------------------------------------
RECIPES = []


def R(rid, title, emoji, meals, appliances, time_min, servings, items, steps, tags="",
      mediterranean=False, extra_dislikes="", cuisines=""):
    RECIPES.append(dict(
        id=rid, title=title, emoji=emoji, meals=meals.split(), appliances=appliances,
        time=time_min, servings=servings, items=items, steps=steps,
        tags=[t for t in tags.split() if t], mediterranean=mediterranean,
        extra_dislikes=[t for t in extra_dislikes.split() if t],
        cuisines=[c for c in cuisines.split() if c],
    ))


ALLOWED_CUISINES = [
    "russian", "homemade", "italian", "mediterranean",
    "asian", "georgian", "middle_east", "mexican",
]

# Cuisine tags for the original 100 recipes (new recipes pass cuisines= directly).
LEGACY_CUISINES = {
    "oatmeal_banana": "homemade",
    "oatmeal_apple": "homemade",
    "buckwheat_apple_porridge": "russian homemade",
    "overnight_water_banana": "homemade",
    "toast_avocado_tomato": "mediterranean homemade",
    "smoothie_apple_banana": "homemade",
    "oatmeal_jam": "homemade",
    "cottage_banana_honey": "homemade",
    "cottage_jam": "homemade",
    "syrniki": "russian homemade",
    "blini": "russian homemade",
    "omelette_tomato_cheese": "homemade",
    "omelette_mushrooms": "homemade",
    "shakshuka": "middle_east",
    "fried_eggs_tomato": "homemade",
    "cheese_sandwich": "homemade",
    "avocado_toast_egg": "mediterranean homemade",
    "buckwheat_milk": "russian homemade",
    "rice_milk_porridge": "russian homemade",
    "muesli_yogurt": "homemade",
    "cottage_casserole": "homemade",
    "oat_omelet_cheese": "homemade",
    "hot_sandwich": "homemade",
    "overnight_oats": "homemade",
    "pumpkin_porridge": "russian homemade",
    "scramble_ham": "homemade",
    "banana_pancakes": "homemade",
    "smoothie_banana": "homemade",
    "smoothie_berry": "homemade",
    "toast_jam": "homemade",
    "cottage_herbs_bread": "russian homemade",
    "yogurt_berries": "homemade",
    "eggs_cheese_greens": "homemade",
    "apple_walnuts_honey": "homemade",
    "curd_mousse": "homemade",
    "chicken_noodle_soup": "russian homemade",
    "rassolnik": "russian homemade",
    "shchi_sauerkraut": "russian homemade",
    "borscht": "russian homemade",
    "vegetable_bean_soup": "mediterranean homemade",
    "lentil_chicken_soup": "homemade",
    "meatball_soup": "homemade",
    "fish_soup": "russian homemade",
    "pumpkin_cream_soup": "homemade",
    "broccoli_cream_soup": "homemade",
    "okroshka": "russian",
    "tomato_rice_soup": "homemade",
    "mushroom_barley_soup": "russian homemade",
    "chicken_buckwheat": "homemade",
    "chakhokhbili": "georgian",
    "meatballs_tomato_rice": "homemade",
    "chicken_plov": "asian homemade",
    "teriyaki_chicken_rice": "asian",
    "chicken_vegetable_ragout": "homemade",
    "warm_turkey_salad": "homemade mediterranean",
    "pork_stir_fry": "asian",
    "pork_roast_potato": "russian homemade",
    "beef_goulash": "russian homemade",
    "pasta_flotsky": "russian homemade",
    "bolognese": "italian",
    "chicken_broccoli_bake": "homemade",
    "beef_zucchini_mushrooms": "homemade",
    "fish_cakes_mash": "russian homemade",
    "tuna_salad": "homemade",
    "tuna_avocado_salad": "mediterranean",
    "vegetable_ragout": "homemade mediterranean",
    "pasta_vegetables": "italian",
    "buckwheat_mushrooms": "russian homemade",
    "potato_pancakes": "russian homemade",
    "zucchini_fritters": "homemade",
    "mexican_beans": "mexican",
    "chickpea_plov": "asian middle_east",
    "lentil_dal": "asian",
    "oven_veg_rice": "homemade",
    "lazy_cabbage_rolls": "russian homemade",
    "mac_cheese": "italian homemade",
    "lavash_pizza": "italian homemade",
    "rice_veg_egg": "asian homemade",
    "mediterranean_bean_salad": "mediterranean",
    "vinaigrette": "russian",
    "sauerkraut_apple_salad": "russian homemade",
    "stewed_cabbage_mushrooms": "russian homemade",
    "chicken_thigh_potato_oven": "homemade",
    "chicken_cream_sauce": "italian homemade",
    "cutlets_mash": "russian homemade",
    "chicken_thigh_rice_oven": "homemade",
    "turkey_cream_mushrooms": "homemade",
    "turkey_veg_oven": "homemade",
    "pork_chops_potato": "homemade",
    "beef_stroganoff": "russian homemade",
    "beef_steak_salad": "homemade",
    "pollock_oven_veg": "homemade",
    "cod_veg_oven": "mediterranean",
    "pink_salmon_cream_rice": "homemade",
    "shrimp_pasta": "italian",
    "shrimp_rice_veg": "asian",
    "potato_mushrooms_cream": "russian homemade",
    "chicken_burger_lavash": "homemade",
    "chicken_shawarma": "middle_east",
    "sausages_mash": "homemade",
}


# ============================== BREAKFASTS ==================================
R("oatmeal_banana", "Овсянка с бананом и орехами", "🥣", "breakfast", ["stove", "microwave", "multicooker"], 10, 1,
  [("oatmeal", 60), ("milk", 200), ("banana", 100), ("walnuts", 15), ("honey", 10), ("salt", 1)],
  ["Засыпьте хлопья в кастрюлю, залейте молоком и добавьте щепотку соли.",
   "Варите 5–7 минут на небольшом огне, помешивая (или 3 минуты в микроволновке).",
   "Выложите в миску, добавьте нарезанный банан, орехи и мёд."], tags="kidFriendly")

R("oatmeal_apple", "Овсянка с яблоком и орехами на воде", "🥣", "breakfast", ["stove", "microwave", "multicooker"], 12, 1,
  [("oatmeal", 60), ("water", 200), ("apple", 120), ("walnuts", 10), ("sugar", 10), ("salt", 1)],
  ["Нарежьте яблоко небольшими кубиками.",
   "Соедините хлопья, воду, яблоко и соль в кастрюле и варите 7–8 минут (или 4 минуты в микроволновке).",
   "Добавьте сахар и рубленые орехи, перемешайте."])

R("buckwheat_apple_porridge", "Гречневая каша с яблоком и орехами", "🌾", "breakfast", ["stove", "microwave", "multicooker"], 20, 1,
  [("buckwheat", 70), ("water", 220), ("apple", 100), ("walnuts", 15), ("sugar", 10), ("salt", 1)],
  ["Промойте гречку, залейте водой, добавьте соль и варите под крышкой 15 минут.",
   "Снимите с огня, добавьте нарезанное яблоко, сахар и орехи.",
   "Накройте крышкой и дайте настояться 5 минут."], tags="light")

R("overnight_water_banana", "Ленивая овсянка на воде с бананом", "🥣", "breakfast", [], 5, 1,
  [("oatmeal", 50), ("water", 150), ("banana", 100), ("walnuts", 10), ("sugar", 5)],
  ["Смешайте в баночке хлопья, воду и сахар.",
   "Добавьте нарезанный банан и орехи, закройте крышкой.",
   "Уберите в холодильник на ночь — утром завтрак готов."], tags="light mealPrep")

R("toast_avocado_tomato", "Тост с авокадо и помидором", "🥑", "breakfast snack", ["toaster"], 7, 1,
  [("bread_sliced", 70), ("avocado", 0.5), ("tomato", 100), ("greens", 5), ("salt", 1), ("black_pepper", 0.5)],
  ["Подсушите хлеб в тостере до румяности.",
   "Разомните авокадо вилкой с солью и перцем и намажьте на тост.",
   "Сверху выложите кружочки помидора и посыпьте зеленью."], tags="quick light", mediterranean=True)

R("smoothie_apple_banana", "Яблочно-банановый смузи", "🥤", "breakfast snack", ["blender"], 5, 1,
  [("apple", 150), ("banana", 100), ("water", 150), ("oatmeal", 20), ("sugar", 5)],
  ["Нарежьте яблоко и банан, положите в чашу блендера.",
   "Добавьте воду, хлопья и сахар, взбейте до однородности."], tags="light", )

R("oatmeal_jam", "Овсянка с вареньем", "🥣", "breakfast", ["stove", "microwave", "multicooker"], 10, 1,
  [("oatmeal", 60), ("milk", 200), ("jam_homemade", 40), ("butter", 5), ("salt", 1)],
  ["Сварите овсянку на молоке с щепоткой соли — 6–7 минут на плите или 3 минуты в микроволновке.",
   "Переложите в миску, добавьте масло и варенье."], tags="kidFriendly")

R("cottage_banana_honey", "Творог с бананом и мёдом", "🍌", "breakfast", [], 5, 1,
  [("cottage_cheese", 180), ("banana", 100), ("sour_cream", 30), ("honey", 10)],
  ["Разомните банан вилкой в пюре.",
   "Смешайте творог со сметаной, добавьте банан и полейте мёдом."], tags="kidFriendly")

R("cottage_jam", "Творог с вареньем и сметаной", "🍯", "breakfast snack", [], 5, 1,
  [("cottage_cheese", 180), ("jam_homemade", 40), ("sour_cream", 30)],
  ["Выложите творог в миску и разомните со сметаной до мягкости.",
   "Добавьте варенье и слегка перемешайте."])

R("syrniki", "Сырники со сметаной и вареньем", "🥞", "breakfast", ["stove"], 25, 2,
  [("cottage_cheese", 400), ("eggs", 2), ("flour", 70), ("sugar", 30), ("salt", 1), ("veg_oil", 20), ("sour_cream", 60), ("jam_homemade", 60)],
  ["Разомните творог с яйцами, сахаром и солью, добавьте муку и замесите мягкое тесто.",
   "Сформируйте сырники, обваляйте в муке.",
   "Обжарьте на разогретом масле по 3–4 минуты с каждой стороны до золотистой корочки.",
   "Подавайте со сметаной и вареньем."], tags="kidFriendly")

R("blini", "Блины на молоке с вареньем", "🥞", "breakfast", ["stove"], 30, 2,
  [("flour", 160), ("milk", 300), ("eggs", 2), ("sugar", 20), ("salt", 2), ("veg_oil", 20), ("butter", 15), ("jam_homemade", 80)],
  ["Взбейте яйца с сахаром и солью, влейте половину молока и всыпьте муку.",
   "Разведите тесто оставшимся молоком и добавьте масло.",
   "Жарьте тонкие блины на раскалённой сковороде по 1–2 минуты с каждой стороны.",
   "Смажьте сливочным маслом и подавайте с вареньем."], tags="kidFriendly")

R("omelette_tomato_cheese", "Омлет с помидорами и сыром", "🍳", "breakfast", ["stove", "microwave"], 12, 1,
  [("eggs", 2), ("milk", 40), ("tomato", 80), ("cheese", 30), ("butter", 5), ("greens", 5), ("salt", 1)],
  ["Взбейте яйца с молоком и солью, добавьте нарезанный помидор.",
   "Вылейте на разогретую сковороду с маслом, готовьте под крышкой 4–5 минут (или в микроволновке 3 минуты).",
   "Посыпьте тёртым сыром и зеленью, дайте сыру расплавиться."])

R("omelette_mushrooms", "Омлет с грибами и зеленью", "🍳", "breakfast", ["stove", "microwave"], 15, 1,
  [("eggs", 2), ("milk", 40), ("mushrooms", 80), ("greens", 5), ("butter", 10), ("salt", 1)],
  ["Обжарьте нарезанные грибы на масле 5–6 минут до румяности.",
   "Залейте взбитыми с молоком яйцами, посолите.",
   "Готовьте под крышкой 3–4 минуты, посыпьте зеленью."])

R("shakshuka", "Шакшука из яиц в томатном соусе", "🍳", "breakfast", ["stove"], 20, 2,
  [("eggs", 4), ("canned_tomatoes", 400), ("onion", 80), ("bell_pepper", 100), ("garlic", 5), ("veg_oil", 20), ("greens", 10), ("salt", 1), ("black_pepper", 1)],
  ["Обжарьте лук и перец на масле 5 минут, добавьте чеснок.",
   "Влейте томаты, посолите, поперчите и тушите 5 минут.",
   "Сделайте лунки, разбейте яйца, накройте крышкой и готовьте 4–5 минут.",
   "Посыпьте зеленью и подавайте прямо в сковороде."])

R("fried_eggs_tomato", "Яичница с помидорами и хлебом", "🍳", "breakfast", ["stove"], 10, 1,
  [("eggs", 2), ("tomato", 100), ("bread_sliced", 60), ("veg_oil", 10), ("greens", 5), ("salt", 1)],
  ["Обжарьте ломтики помидора на масле по 2 минуты с каждой стороны.",
   "Разбейте рядом яйца, посолите и готовьте до желаемой степени готовности.",
   "Подавайте с хлебом и зеленью."])

R("cheese_sandwich", "Бутерброд с сыром и помидором", "🥪", "breakfast snack", [], 5, 1,
  [("bread_sliced", 70), ("cheese", 40), ("tomato", 60), ("butter", 10), ("greens", 3)],
  ["Намажьте хлеб сливочным маслом.",
   "Выложите ломтики сыра и помидора, посыпьте зеленью."])

R("avocado_toast_egg", "Тосты с авокадо и яйцом", "🥑", "breakfast", ["toaster", "stove"], 12, 1,
  [("bread_sliced", 70), ("avocado", 0.5), ("eggs", 2), ("salt", 1), ("black_pepper", 0.5)],
  ["Подсушите хлеб в тостере.",
   "Разомните мякоть авокадо вилкой с солью и перцем и намажьте на тост.",
   "Обжарьте яйца на сковороде и выложите сверху."])

R("buckwheat_milk", "Гречневая каша с молоком", "🌾", "breakfast", ["stove", "microwave", "multicooker"], 20, 1,
  [("buckwheat", 60), ("milk", 200), ("butter", 10), ("sugar", 10), ("salt", 1)],
  ["Промойте гречку, всыпьте в кипящее молоко с солью.",
   "Варите на маленьком огне 15 минут под крышкой (в мультиварке — режим «Каша»).",
   "Добавьте масло и сахар по вкусу."])

R("rice_milk_porridge", "Рисовая молочная каша с яблоком", "🍚", "breakfast", ["stove", "microwave", "multicooker"], 25, 1,
  [("rice", 60), ("milk", 250), ("apple", 100), ("sugar", 15), ("butter", 10), ("salt", 1)],
  ["Доведите молоко до кипения, добавьте промытый рис и соль.",
   "Варите на маленьком огне 15–18 минут, часто помешивая.",
   "За 3 минуты до готовности добавьте тёртое яблоко, сахар и масло."], tags="kidFriendly light")

R("muesli_yogurt", "Мюсли с йогуртом и ягодами", "🥣", "breakfast", [], 5, 1,
  [("oatmeal", 40), ("yogurt", 150), ("frozen_berries", 60), ("honey", 10)],
  ["Выложите йогурт в миску, добавьте хлопья и ягоды.",
   "Полейте мёдом и дайте постоять 3 минуты."], tags="light")

R("cottage_casserole", "Творожная запеканка с яблоком", "🍮", "breakfast", ["oven"], 40, 3,
  [("cottage_cheese", 500), ("eggs", 3), ("apple", 150), ("oatmeal", 40), ("sugar", 40), ("sour_cream", 60), ("butter", 10), ("salt", 1)],
  ["Разомните творог с яйцами, сахаром и солью до однородности.",
   "Добавьте овсяные хлопья, сметану и нарезанное яблоко.",
   "Выложите в смазанную маслом форму и запекайте 30 минут при 180 °C.",
   "Дайте немного остыть и нарежьте порциями."], tags="kidFriendly mealPrep")

R("oat_omelet_cheese", "Овсяноблин с сыром", "🥞", "breakfast", ["stove"], 12, 1,
  [("eggs", 2), ("oatmeal", 30), ("milk", 30), ("cheese", 40), ("veg_oil", 10), ("greens", 5), ("salt", 1)],
  ["Смешайте яйца, хлопья, молоко и соль, дайте постоять 3 минуты.",
   "Вылейте на смазанную маслом сковороду и жарьте под крышкой 3 минуты.",
   "Переверните, посыпьте сыром и зеленью, сложите пополам."])

R("hot_sandwich", "Горячие бутерброды с сыром и помидорами", "🥪", "breakfast snack", ["oven", "microwave"], 12, 2,
  [("bread_sliced", 140), ("cheese", 100), ("tomato", 120), ("garlic", 5), ("mayonnaise", 30), ("greens", 5)],
  ["Намажьте хлеб тонким слоем майонеза с измельчённым чесноком.",
   "Сверху выложите кружочки помидора и тёртый сыр.",
   "Запекайте 7–8 минут при 200 °C или готовьте в микроволновке 2–3 минуты до расплавления сыра."], tags="kidFriendly")

R("overnight_oats", "Ленивая овсянка с яблоком и мёдом", "🥣", "breakfast", [], 5, 1,
  [("oatmeal", 50), ("yogurt", 100), ("milk", 80), ("apple", 100), ("honey", 10), ("walnuts", 10)],
  ["Смешайте в баночке хлопья, йогурт и молоко.",
   "Добавьте тёртое яблоко, мёд и орехи, закройте крышкой.",
   "Уберите в холодильник на ночь — утром завтрак готов."], tags="light mealPrep")

R("pumpkin_porridge", "Тыквенная каша с рисом", "🎃", "breakfast", ["stove", "microwave", "multicooker"], 30, 2,
  [("pumpkin", 300), ("rice", 100), ("milk", 400), ("butter", 15), ("sugar", 20), ("salt", 1)],
  ["Нарежьте тыкву кубиками, залейте молоком и доведите до кипения.",
   "Добавьте промытый рис и соль, варите на маленьком огне 20–25 минут.",
   "Заправьте маслом и сахаром, разомните тыкву ложкой."], tags="kidFriendly")

R("scramble_ham", "Скрэмбл с ветчиной и сыром", "🍳", "breakfast", ["stove"], 10, 1,
  [("eggs", 3), ("ham", 60), ("cheese", 30), ("butter", 10), ("greens", 5), ("salt", 0.5)],
  ["Растопите масло, обжарьте нарезанную ветчину 1 минуту.",
   "Влейте взбитые с солью яйца и помешивайте лопаткой 2–3 минуты.",
   "Снимите с огня, добавьте сыр и зелень."])

R("banana_pancakes", "Панкейки с бананом", "🥞", "breakfast", ["stove"], 20, 2,
  [("banana", 200), ("eggs", 2), ("oatmeal", 80), ("milk", 80), ("veg_oil", 15), ("honey", 20), ("salt", 1)],
  ["Разомните банан вилкой, смешайте с яйцами и молоком.",
   "Добавьте хлопья и соль, дайте тесту постоять 5 минут.",
   "Жарьте маленькие панкейки на сковороде с маслом по 2 минуты с каждой стороны.",
   "Полейте мёдом."], tags="kidFriendly")

R("smoothie_banana", "Смузи с бананом и овсянкой", "🥤", "breakfast snack", ["blender"], 5, 1,
  [("banana", 120), ("milk", 200), ("oatmeal", 25), ("honey", 10)],
  ["Положите в чашу блендера банан, хлопья, молоко и мёд.",
   "Взбейте до однородности 30–40 секунд и перелейте в стакан."], tags="light")

R("smoothie_berry", "Ягодный смузи с йогуртом", "🥤", "breakfast snack", ["blender"], 5, 1,
  [("frozen_berries", 100), ("yogurt", 150), ("banana", 80), ("honey", 10)],
  ["Сложите ягоды, банан, йогурт и мёд в чашу блендера.",
   "Взбейте до гладкости и сразу подавайте."], tags="light")

R("toast_jam", "Тост с маслом и вареньем", "🍞", "breakfast snack", ["toaster"], 5, 1,
  [("bread_sliced", 70), ("butter", 15), ("jam_homemade", 40)],
  ["Подсушите хлеб в тостере до румяности.",
   "Смажьте сливочным маслом и вареньем."], tags="kidFriendly")

R("cottage_herbs_bread", "Творог с зеленью на бородинском хлебе", "🥪", "snack", [], 5, 1,
  [("cottage_cheese", 150), ("greens", 10), ("sour_cream", 20), ("bread_borodinsky", 60), ("salt", 1)],
  ["Разомните творог со сметаной, солью и рубленой зеленью.",
   "Намажьте на ломтик бородинского хлеба."])

R("yogurt_berries", "Йогурт с ягодами и орехами", "🥣", "snack", [], 5, 1,
  [("yogurt", 200), ("frozen_berries", 60), ("walnuts", 15), ("honey", 10)],
  ["Выложите йогурт в креманку.",
   "Добавьте ягоды и рубленые орехи, полейте мёдом."], tags="light", mediterranean=True)

R("eggs_cheese_greens", "Яйца с сыром и зеленью", "🥚", "breakfast snack", [], 10, 1,
  [("eggs", 2), ("cheese", 40), ("greens", 10), ("salt", 0.5)],
  ["Отваренные заранее яйца очистите и разрежьте пополам.",
   "Начините половинки тёртым сыром с рубленой зеленью, посолите."], tags="light")

R("apple_walnuts_honey", "Яблоко с орехами и мёдом", "🍎", "snack", [], 5, 1,
  [("apple", 200), ("walnuts", 20), ("honey", 15)],
  ["Нарежьте яблоко дольками.",
   "Посыпьте рублеными орехами и полейте мёдом."], tags="light")

R("curd_mousse", "Творожный мусс с бананом", "🍧", "snack", ["blender"], 5, 1,
  [("cottage_cheese", 180), ("banana", 100), ("sour_cream", 40), ("honey", 10)],
  ["Сложите творог, банан, сметану и мёд в чашу блендера.",
   "Взбейте до пышного мусса и переложите в креманку."])

# ================================= SOUPS ====================================
R("chicken_noodle_soup", "Куриный суп с лапшой на бульоне", "🍲", "lunch", ["stove", "multicooker"], 35, 4,
  [("broth_homemade", 1500), ("chicken_fillet", 200), ("potato", 300), ("carrot", 100), ("onion", 100), ("pasta", 80), ("greens", 10), ("salt", 2), ("black_pepper", 1)],
  ["Доведите бульон до кипения, положите нарезанный кубиками картофель.",
   "Мелко нарежьте лук и морковь, обжарьте 3 минуты и отправьте в кастрюлю.",
   "Через 10 минут добавьте нарезанное филе и макароны, варите ещё 7–8 минут.",
   "Посолите, поперчите и посыпьте зеленью."], tags="mealPrep kidFriendly")

R("rassolnik", "Рассольник с перловкой", "🥒", "lunch", ["stove", "multicooker"], 50, 4,
  [("broth_homemade", 1500), ("pearl_barley", 80), ("potato", 300), ("carrot", 100), ("onion", 100), ("pickles_homemade", 200), ("tomato_paste", 20), ("veg_oil", 20), ("sour_cream", 60), ("greens", 10), ("salt", 2), ("black_pepper", 1)],
  ["Промытую перловку отварите в бульоне 20 минут.",
   "Добавьте картофель, обжаренные лук с морковью и томатной пастой.",
   "Через 10 минут положите нарезанные солёные огурцы и варите ещё 7 минут.",
   "Дайте настояться под крышкой, подавайте со сметаной и зеленью."], tags="mealPrep")

R("shchi_sauerkraut", "Щи из квашеной капусты с бульоном", "🥬", "lunch", ["stove", "multicooker"], 45, 4,
  [("broth_homemade", 1500), ("sauerkraut_homemade", 350), ("potato", 300), ("carrot", 80), ("onion", 80), ("tomato_paste", 20), ("veg_oil", 20), ("sour_cream", 60), ("greens", 10), ("salt", 1)],
  ["Доведите бульон до кипения, положите картофель и квашеную капусту.",
   "Обжарьте лук с морковью и томатной пастой, добавьте в кастрюлю.",
   "Варите на маленьком огне 20 минут, посолите по вкусу.",
   "Подавайте со сметаной и зеленью."], tags="mealPrep")

R("borscht", "Борщ с говядиной", "🍲", "lunch", ["stove", "multicooker"], 90, 5,
  [("beef_pulp", 400), ("water", 1500), ("potato", 300), ("cabbage", 200), ("beetroot", 150), ("carrot", 100), ("onion", 100), ("tomato_paste", 40), ("veg_oil", 25), ("garlic", 10), ("sour_cream", 80), ("greens", 10), ("salt", 3), ("black_pepper", 1)],
  ["Залейте мясо водой, доведите до кипения и варите на маленьком огне 50 минут.",
   "Достаньте мясо, нарежьте кусочками, верните в бульон и добавьте картофель и капусту.",
   "Обжарьте лук, морковь и свёклу с томатной пастой 7 минут и отправьте в кастрюлю.",
   "Варите 15 минут, добавьте чеснок и зелень, дайте настояться. Подавайте со сметаной."], tags="mealPrep")

R("vegetable_bean_soup", "Овощной суп с фасолью", "🥣", "lunch", ["stove", "multicooker"], 30, 4,
  [("water", 1400), ("potato", 300), ("carrot", 100), ("onion", 100), ("cabbage", 200), ("beans_canned", 200), ("tomato_paste", 25), ("veg_oil", 20), ("greens", 10), ("salt", 2), ("black_pepper", 1)],
  ["Поставьте воду с нарезанным картофелем на огонь.",
   "Обжарьте лук, морковь и томатную пасту 5 минут, добавьте в кастрюлю вместе с капустой.",
   "Через 10 минут положите фасоль, посолите и поперчите, варите ещё 5 минут.",
   "Посыпьте зеленью."], tags="mealPrep light", mediterranean=True)

R("lentil_chicken_soup", "Чечевичный суп с курицей", "🍲", "lunch", ["stove", "multicooker"], 40, 4,
  [("water", 1500), ("lentils", 120), ("chicken_fillet", 250), ("potato", 200), ("carrot", 100), ("onion", 100), ("tomato_paste", 20), ("veg_oil", 20), ("garlic", 5), ("greens", 10), ("salt", 2), ("black_pepper", 1)],
  ["Промойте чечевицу и отправьте в кипящую воду на 10 минут.",
   "Добавьте картофель и нарезанное филе.",
   "Обжарьте лук с морковью и томатной пастой, добавьте в суп.",
   "Варите ещё 10 минут, посолите, поперчите и посыпьте зеленью."], tags="mealPrep")

R("meatball_soup", "Суп с фрикадельками", "🍲", "lunch", ["stove", "multicooker"], 35, 4,
  [("water", 1500), ("chicken_mince", 300), ("rice", 60), ("potato", 300), ("carrot", 100), ("onion", 100), ("greens", 10), ("salt", 2), ("black_pepper", 1)],
  ["Скатайте из фарша с солью и перцем небольшие фрикадельки.",
   "В кипящую воду положите картофель и промытый рис.",
   "Через 8 минут опустите фрикадельки и обжаренные лук с морковью.",
   "Варите 10 минут на маленьком огне, посыпьте зеленью."], tags="mealPrep kidFriendly")

R("fish_soup", "Уха из минтая с рисом", "🐟", "lunch", ["stove", "multicooker"], 35, 4,
  [("water", 1500), ("pollock", 400), ("potato", 300), ("rice", 60), ("carrot", 100), ("onion", 100), ("greens", 10), ("veg_oil", 15), ("salt", 2), ("black_pepper", 1)],
  ["Доведите воду до кипения, добавьте картофель и рис.",
   "Обжарьте лук с морковью 4 минуты и отправьте в кастрюлю.",
   "Через 10 минут положите кусочки рыбы, посолите и поперчите.",
   "Варите 7 минут, посыпьте зеленью и дайте настояться."], tags="mealPrep light")

R("pumpkin_cream_soup", "Крем-суп из тыквы", "🎃", "lunch", ["blender"], 35, 3,
  [("pumpkin", 600), ("potato", 200), ("carrot", 100), ("onion", 80), ("garlic", 5), ("milk", 150), ("butter", 20), ("water", 600), ("salt", 1), ("black_pepper", 1)],
  ["Нарежьте овощи кубиками, залейте водой и варите 20 минут до мягкости.",
   "Добавьте молоко и масло, пробейте блендером до гладкого пюре.",
   "Посолите, поперчите и прогрейте ещё 2 минуты."], tags="light")

R("broccoli_cream_soup", "Крем-суп из брокколи с сыром", "🥦", "lunch", ["blender"], 30, 3,
  [("broccoli", 400), ("potato", 200), ("onion", 80), ("milk", 150), ("cheese", 60), ("butter", 20), ("water", 600), ("salt", 1), ("black_pepper", 0.5)],
  ["Отварите картофель и брокколи в воде 15 минут.",
   "Добавьте обжаренный на масле лук, молоко и половину сыра, пробейте блендером.",
   "Прогрейте суп, посолите и подавайте с оставшимся сыром."], tags="light")

R("okroshka", "Окрошка на кефире с яйцом", "🥒", "lunch", [], 20, 3,
  [("kefir", 750), ("potato", 250), ("eggs", 3), ("cucumber", 200), ("greens", 20), ("sour_cream", 60), ("salt", 1)],
  ["Нарежьте отваренные заранее картофель и яйца кубиками.",
   "Добавьте нарезанный огурец и рубленую зелень.",
   "Залейте кефиром со сметаной, посолите и перемешайте. Подавайте охлаждённой."], tags="light")

R("tomato_rice_soup", "Томатный суп с рисом и зеленью", "🍅", "lunch", ["stove", "multicooker"], 30, 4,
  [("water", 1000), ("canned_tomatoes", 400), ("rice", 80), ("onion", 100), ("carrot", 80), ("garlic", 5), ("veg_oil", 20), ("sugar", 5), ("greens", 10), ("salt", 2), ("black_pepper", 1)],
  ["Обжарьте лук, морковь и чеснок на масле 5 минут.",
   "Добавьте томаты, сахар и воду, доведите до кипения.",
   "Всыпьте рис, посолите и варите 15 минут на маленьком огне.",
   "Посыпьте зеленью и перцем."], tags="mealPrep light")

R("mushroom_barley_soup", "Грибная похлёбка с перловкой", "🍄", "lunch", ["stove", "multicooker"], 50, 4,
  [("water", 1500), ("mushrooms", 300), ("pearl_barley", 90), ("potato", 300), ("carrot", 100), ("onion", 100), ("veg_oil", 20), ("greens", 10), ("salt", 2), ("black_pepper", 1)],
  ["Перловку промойте и отварите в воде 20 минут.",
   "Обжарьте грибы с луком и морковью до румяности.",
   "Добавьте в кастрюлю картофель и зажарку, варите 15 минут.",
   "Посолите, поперчите, посыпьте зеленью."], tags="mealPrep")

# ================================= MAINS ====================================
R("chicken_buckwheat", "Гречка с курицей на сковороде", "🍗", "lunch dinner", ["stove", "multicooker"], 35, 3,
  [("chicken_fillet", 400), ("buckwheat", 180), ("onion", 120), ("carrot", 100), ("veg_oil", 25), ("salt", 2), ("black_pepper", 1), ("water", 400)],
  ["Обжарьте нарезанное куриное филе на масле 5–6 минут.",
   "Добавьте лук и морковь, готовьте ещё 4 минуты.",
   "Всыпьте промытую гречку, влейте воду, посолите и поперчите.",
   "Готовьте под крышкой на маленьком огне 15 минут до впитывания воды."], tags="mealPrep onePan")

R("chicken_thigh_potato_oven", "Куриные бёдра с картофелем в духовке", "🍗", "dinner", ["oven"], 55, 4,
  [("chicken_thigh", 600), ("potato", 700), ("onion", 120), ("carrot", 120), ("garlic", 10), ("veg_oil", 30), ("salt", 3), ("black_pepper", 1), ("greens", 10)],
  ["Нарежьте картофель, лук и морковь крупно, выложите в форму.",
   "Сверху разложите куриные бёдра, посыпьте солью, перцем и измельчённым чесноком, полейте маслом.",
   "Запекайте 40–45 минут при 200 °C до золотистой корочки.",
   "Посыпьте зеленью и дайте немного отдохнуть."], tags="mealPrep kidFriendly")

R("chicken_cream_sauce", "Куриное филе в сливочно-чесночном соусе", "🍗", "dinner", ["stove"], 25, 3,
  [("chicken_fillet", 450), ("sour_cream", 150), ("milk", 100), ("garlic", 10), ("cheese", 50), ("butter", 15), ("veg_oil", 10), ("salt", 1.5), ("black_pepper", 1), ("greens", 10)],
  ["Нарежьте филе полосками и обжарьте на масле 7 минут до румяности.",
   "Добавьте сливочное масло и чеснок, влейте молоко со сметаной.",
   "Тушите 5 минут, посолите, поперчите и добавьте тёртый сыр.",
   "Посыпьте зеленью и подавайте."], tags="onePan")

R("chakhokhbili", "Чахохбили из курицы", "🍗", "lunch dinner", ["stove", "multicooker"], 45, 4,
  [("chicken_thigh", 600), ("tomato", 400), ("onion", 150), ("bell_pepper", 150), ("garlic", 10), ("greens", 20), ("butter", 20), ("salt", 2), ("black_pepper", 1)],
  ["Обжарьте курицу на сливочном масле 7–8 минут.",
   "Добавьте лук и болгарский перец, тушите 10 минут.",
   "Положите нарезанные помидоры с солью и перцем, тушите ещё 20 минут под крышкой.",
   "Добавьте чеснок и зелень, дайте настояться."], tags="mealPrep")

R("cutlets_mash", "Домашние котлеты с картофельным пюре", "🍖", "dinner", ["stove"], 35, 3,
  [("cutlets_homemade", 500), ("potato", 700), ("milk", 100), ("butter", 30), ("salt", 2), ("greens", 10)],
  ["Обжарьте котлеты на среднем огне по 6–7 минут с каждой стороны.",
   "Отварите картофель в подсоленной воде 20 минут.",
   "Слейте воду, разомните с молоком и маслом до пюре.",
   "Подавайте котлеты с пюре и зеленью."], tags="kidFriendly")

R("meatballs_tomato_rice", "Тефтели в томатном соусе с рисом", "🍚", "lunch dinner", ["stove", "oven"], 45, 4,
  [("chicken_mince", 450), ("rice", 120), ("onion", 100), ("eggs", 1), ("tomato_sauce_homemade", 350), ("sour_cream", 60), ("veg_oil", 20), ("salt", 2), ("black_pepper", 1), ("water", 200)],
  ["Смешайте фарш с отварным рисом, тёртым луком, яйцом, солью и перцем.",
   "Скатайте шарики и обжарьте их на масле до румяности.",
   "Смешайте томатный соус со сметаной и водой, залейте тефтели.",
   "Тушите под крышкой 20 минут на маленьком огне."], tags="mealPrep kidFriendly")

R("chicken_plov", "Плов с курицей", "🍚", "lunch dinner", ["stove", "multicooker"], 45, 4,
  [("chicken_fillet", 450), ("rice", 350), ("carrot", 200), ("onion", 150), ("garlic", 20), ("veg_oil", 40), ("salt", 3), ("black_pepper", 1), ("water", 700)],
  ["Обжарьте курицу кусочками на масле 7 минут.",
   "Добавьте соломкой нарезанные лук и морковь, готовьте ещё 7 минут.",
   "Всыпьте промытый рис, разровняйте, воткните головку чеснока, влейте воду с солью и специями.",
   "Готовьте под крышкой на маленьком огне 20 минут, не перемешивая."], tags="mealPrep kidFriendly onePan")

R("teriyaki_chicken_rice", "Курица «Терияки» с рисом и брокколи", "🍱", "lunch dinner", ["stove"], 30, 3,
  [("chicken_fillet", 450), ("rice", 180), ("soy_sauce", 60), ("honey", 30), ("garlic", 10), ("veg_oil", 15), ("broccoli", 200), ("salt", 1)],
  ["Отварите рис согласно инструкции на упаковке.",
   "Обжарьте полоски курицы на масле 6–7 минут.",
   "Смешайте соевый соус, мёд и чеснок, влейте к курице и прогрейте 2 минуты.",
   "Отварите брокколи 4 минуты и подавайте вместе с рисом и курицей."])

R("chicken_vegetable_ragout", "Овощное рагу с курицей", "🥘", "lunch dinner", ["stove", "multicooker"], 45, 4,
  [("chicken_fillet", 400), ("potato", 350), ("zucchini", 250), ("tomato", 200), ("bell_pepper", 150), ("carrot", 100), ("onion", 100), ("veg_oil", 25), ("garlic", 5), ("greens", 10), ("salt", 2), ("black_pepper", 1)],
  ["Обжарьте курицу кусочками на масле 5 минут.",
   "Добавьте лук, морковь, картофель и кабачки, готовьте 7 минут.",
   "Положите помидоры и перец, посолите, поперчите, влейте полстакана воды.",
   "Тушите под крышкой 20 минут, добавьте чеснок и зелень."], tags="mealPrep onePan light")

R("chicken_thigh_rice_oven", "Куриные бёдра с рисом и морковью в духовке", "🍗", "dinner", ["oven"], 60, 4,
  [("chicken_thigh", 600), ("rice", 250), ("carrot", 150), ("onion", 100), ("garlic", 10), ("veg_oil", 25), ("salt", 3), ("black_pepper", 1), ("water", 550)],
  ["Выложите в форму промытый рис, соломку моркови и лук.",
   "Разложите куриные бёдра, посыпьте солью, перцем и чесноком, полейте маслом.",
   "Влейте горячую воду, накройте фольгой и запекайте 30 минут при 190 °C.",
   "Снимите фольгу и запекайте ещё 15 минут до румяной корочки."], tags="mealPrep kidFriendly")

R("turkey_cream_mushrooms", "Филе индейки в сливках с грибами", "🦃", "dinner", ["stove"], 30, 3,
  [("turkey_fillet", 450), ("mushrooms", 250), ("onion", 80), ("sour_cream", 150), ("butter", 20), ("garlic", 5), ("salt", 1.5), ("black_pepper", 1), ("greens", 10)],
  ["Обжарьте грибы с луком на сливочном масле 8 минут.",
   "Добавьте полоски индейки и готовьте ещё 7 минут.",
   "Влейте сметану, посолите, поперчите и тушите 5 минут.",
   "Посыпьте зеленью и подавайте."], tags="onePan")

R("turkey_veg_oven", "Индейка с овощами в духовке", "🦃", "dinner", ["oven"], 45, 4,
  [("turkey_fillet", 500), ("zucchini", 250), ("bell_pepper", 200), ("tomato", 200), ("onion", 100), ("veg_oil", 25), ("salt", 2), ("black_pepper", 1), ("greens", 10)],
  ["Нарежьте индейку и овощи крупными кусками, выложите в форму.",
   "Полейте маслом, посолите, поперчите и перемешайте.",
   "Запекайте 30 минут при 200 °C.",
   "Посыпьте зеленью перед подачей."], tags="mealPrep light")

R("warm_turkey_salad", "Тёплый салат с индейкой и овощами", "🥗", "lunch dinner", ["stove"], 25, 2,
  [("turkey_fillet", 300), ("cucumber", 150), ("tomato", 200), ("cabbage", 100), ("veg_oil", 20), ("soy_sauce", 20), ("salt", 0.5), ("greens", 10)],
  ["Обжарьте индейку полосками на масле 7–8 минут, влейте соевый соус.",
   "Нарежьте овощи и капусту, выложите на тарелку.",
   "Сверху положите тёплую индейку, полейте маслом и посыпьте зеленью."], tags="light")

R("pork_chops_potato", "Свиные отбивные с картофелем по-деревенски", "🥩", "dinner", ["oven"], 55, 4,
  [("pork_neck", 550), ("potato", 700), ("onion", 120), ("garlic", 10), ("veg_oil", 25), ("salt", 3), ("black_pepper", 1), ("greens", 10)],
  ["Нарежьте картофель дольками, смешайте с маслом, солью и перцем, выложите на противень.",
   "Запекайте картофель 20 минут при 200 °C.",
   "Свинину отбейте, посолите и поперчите, выложите рядом с картофелем и посыпьте луком.",
   "Запекайте ещё 20–25 минут до готовности мяса."], tags="kidFriendly")

R("pork_stir_fry", "Свинина с овощами и рисом по-азиатски", "🥡", "lunch dinner", ["stove"], 30, 3,
  [("pork_neck", 400), ("bell_pepper", 200), ("carrot", 100), ("onion", 100), ("soy_sauce", 50), ("honey", 15), ("garlic", 10), ("veg_oil", 20), ("rice", 180), ("salt", 1)],
  ["Отварите рис до готовности.",
   "Обжарьте полоски свинины на сильном огне 6 минут.",
   "Добавьте овощи и готовьте ещё 5 минут, помешивая.",
   "Влейте соевый соус с мёдом и чесноком, прогрейте минуту и подавайте с рисом."])

R("pork_roast_potato", "Жаркое из свинины с картофелем", "🥘", "lunch dinner", ["stove", "oven", "multicooker"], 60, 4,
  [("pork_neck", 450), ("potato", 700), ("onion", 120), ("carrot", 120), ("tomato_paste", 30), ("garlic", 5), ("veg_oil", 25), ("salt", 2), ("black_pepper", 1), ("water", 450), ("greens", 10)],
  ["Обжарьте свинину кубиками на масле 7 минут.",
   "Добавьте лук, морковь и томатную пасту, готовьте 5 минут.",
   "Положите картофель, влейте воду, посолите и поперчите.",
   "Тушите под крышкой 35 минут (или запекайте в горшочках при 180 °C). Посыпьте зеленью."], tags="mealPrep")

R("beef_stroganoff", "Бефстроганов из говядины с пюре", "🥩", "dinner", ["stove"], 40, 4,
  [("beef_pulp", 450), ("onion", 120), ("mushrooms", 150), ("sour_cream", 150), ("tomato_paste", 25), ("flour", 15), ("potato", 700), ("milk", 100), ("butter", 25), ("veg_oil", 20), ("salt", 3), ("black_pepper", 1)],
  ["Нарежьте говядину соломкой, обжарьте на сильном огне 4 минуты и отложите.",
   "Обжарьте лук с грибами, добавьте томатную пасту и муку, влейте сметану с половиной стакана воды.",
   "Верните мясо, посолите, поперчите и тушите 12–15 минут.",
   "Отварите картофель и разомните с молоком и маслом. Подавайте вдвоём."], tags="mealPrep")

R("beef_goulash", "Гуляш из говядины с гречкой", "🥘", "lunch dinner", ["stove", "multicooker"], 70, 4,
  [("beef_pulp", 500), ("onion", 120), ("carrot", 100), ("tomato_paste", 40), ("flour", 20), ("veg_oil", 25), ("garlic", 5), ("salt", 2), ("black_pepper", 1), ("water", 450), ("buckwheat", 200)],
  ["Обжарьте говядину кубиками на масле 7 минут.",
   "Добавьте лук, морковь, томатную пасту и муку, перемешайте.",
   "Влейте воду, посолите, поперчите и тушите под крышкой 45 минут на маленьком огне.",
   "Отварите гречку и подавайте с гуляшом, посыпав чесноком и зеленью."], tags="mealPrep")

R("beef_steak_salad", "Стейк с овощным салатом", "🥩", "dinner", ["stove"], 20, 2,
  [("beef_pulp", 350), ("tomato", 200), ("cucumber", 150), ("greens", 15), ("veg_oil", 20), ("salt", 1.5), ("black_pepper", 1)],
  ["Обсушите мясо, посолите и поперчите.",
   "Обжарьте стейк на раскалённой сковороде по 4–5 минут с каждой стороны, дайте отдохнуть 5 минут.",
   "Нарежьте овощи, заправьте маслом и солью, подавайте рядом со стейком."])

R("pasta_flotsky", "Макароны по-флотски", "🍝", "lunch dinner", ["stove"], 30, 4,
  [("pasta", 350), ("minced_meat", 450), ("onion", 120), ("tomato_paste", 30), ("veg_oil", 20), ("salt", 2), ("black_pepper", 1), ("cheese", 40)],
  ["Отварите макароны в подсоленной воде до готовности.",
   "Обжарьте лук на масле 3 минуты, добавьте фарш и готовьте 10 минут, разбивая комочки.",
   "Добавьте томатную пасту, соль, перец и макароны, перемешайте.",
   "Прогрейте 2 минуты и посыпьте тёртым сыром."], tags="mealPrep kidFriendly")

R("bolognese", "Паста болоньезе", "🍝", "lunch dinner", ["stove"], 40, 4,
  [("pasta", 350), ("minced_meat", 450), ("canned_tomatoes", 400), ("onion", 100), ("carrot", 80), ("garlic", 10), ("veg_oil", 20), ("salt", 2), ("black_pepper", 1), ("cheese", 40), ("greens", 5)],
  ["Обжарьте лук, морковь и чеснок на масле 5 минут.",
   "Добавьте фарш и готовьте 8 минут, разбивая комочки.",
   "Влейте томаты, посолите, поперчите и тушите 15 минут.",
   "Отварите пасту и подавайте с соусом, посыпав сыром и зеленью."], tags="mealPrep kidFriendly")

R("pollock_oven_veg", "Минтай, запечённый с овощами", "🐟", "dinner", ["oven"], 45, 4,
  [("pollock", 500), ("potato", 350), ("carrot", 150), ("onion", 100), ("sour_cream", 100), ("cheese", 60), ("veg_oil", 20), ("salt", 2), ("black_pepper", 1), ("greens", 10)],
  ["Нарежьте картофель и морковь тонкими ломтиками, выложите в форму с луком и маслом.",
   "Сверху разложите филе минтая, посолите и поперчите.",
   "Смажьте сметаной, посыпьте сыром и запекайте 30 минут при 190 °C.",
   "Посыпьте зеленью."], tags="mealPrep light")

R("cod_veg_oven", "Треска с кабачками и перцем в духовке", "🐟", "dinner", ["oven"], 40, 3,
  [("cod", 450), ("zucchini", 250), ("tomato", 200), ("bell_pepper", 150), ("onion", 80), ("veg_oil", 20), ("salt", 1.5), ("black_pepper", 1), ("greens", 10)],
  ["Нарежьте овощи крупно, смешайте с маслом, солью и перцем, выложите в форму.",
   "Сверху положите филе трески, посолите.",
   "Запекайте 25 минут при 200 °C.",
   "Посыпьте зеленью и подавайте."], tags="mealPrep light", mediterranean=True)

R("chicken_broccoli_bake", "Куриная запеканка с брокколи и сыром", "🥦", "lunch dinner", ["oven"], 40, 4,
  [("chicken_fillet", 500), ("broccoli", 300), ("sour_cream", 150), ("cheese", 100), ("eggs", 2), ("garlic", 10), ("veg_oil", 15), ("salt", 2), ("black_pepper", 1)],
  ["Нарежьте куриное филе и брокколи небольшими кусочками, выложите в смазанную маслом форму.",
   "Взбейте яйца со сметаной, солью, перцем и чесноком, залейте курицу с брокколи.",
   "Посыпьте тёртым сыром и запекайте 30 минут при 190 °C до румяной корочки."], tags="mealPrep light")

R("beef_zucchini_mushrooms", "Говядина с кабачками и грибами", "🥘", "lunch dinner", ["stove", "multicooker"], 40, 4,
  [("beef_pulp", 450), ("zucchini", 250), ("mushrooms", 200), ("onion", 80), ("tomato_paste", 30), ("garlic", 5), ("veg_oil", 20), ("salt", 2), ("black_pepper", 1), ("water", 100), ("greens", 10)],
  ["Обжарьте говядину кусочками на масле 7 минут.",
   "Добавьте лук и грибы, готовьте ещё 6 минут.",
   "Положите кабачки и томатную пасту, влейте воду, посолите и поперчите.",
   "Тушите под крышкой 20 минут, добавьте чеснок и зелень."], tags="mealPrep onePan")

R("pink_salmon_cream_rice", "Кижуч в сливочном соусе с рисом", "🐟", "dinner", ["stove", "oven"], 35, 3,
  [("pink_salmon", 450), ("rice", 180), ("milk", 150), ("sour_cream", 80), ("cheese", 50), ("butter", 15), ("onion", 80), ("salt", 1.5), ("black_pepper", 1), ("greens", 10)],
  ["Отварите рис до готовности.",
   "Обжарьте лук на сливочном масле, добавьте кусочки горбуши и готовьте 4 минуты.",
   "Влейте молоко со сметаной, посолите и тушите 7 минут.",
   "Добавьте сыр, дайте расплавиться и подавайте с рисом, посыпав зеленью."])

R("fish_cakes_mash", "Рыбные котлеты из минтая с пюре", "🐟", "lunch dinner", ["stove"], 45, 4,
  [("pollock", 500), ("eggs", 2), ("onion", 100), ("flour", 50), ("potato", 700), ("milk", 100), ("butter", 25), ("veg_oil", 35), ("salt", 3), ("black_pepper", 1)],
  ["Пропустите филе минтая с луком через мясорубку или измельчите блендером.",
   "Добавьте яйца, муку, соль и перец, перемешайте фарш.",
   "Обжарьте котлеты на масле по 4 минуты с каждой стороны.",
   "Отварите картофель и разомните с молоком и маслом. Подавайте с котлетами."], tags="kidFriendly")

R("tuna_salad", "Салат с тунцом, яйцом и кукурузой", "🥗", "lunch dinner", [], 15, 2,
  [("canned_tuna", 185), ("eggs", 3), ("corn_canned", 170), ("cucumber", 150), ("greens", 10), ("mayonnaise", 60), ("salt", 0.5)],
  ["Слейте жидкость из тунца и разомните вилкой.",
   "Нарежьте отваренные заранее яйца и огурец кубиками, добавьте кукурузу.",
   "Смешайте с тунцом, майонезом и солью, посыпьте зеленью."], tags="quick")

R("tuna_avocado_salad", "Салат с тунцом и авокадо", "🥑", "breakfast lunch", [], 10, 1,
  [("canned_tuna", 150), ("avocado", 0.5), ("greens", 5), ("veg_oil", 10), ("salt", 0.5)],
  ["Слейте жидкость из тунца и разомните его вилкой.",
   "Нарежьте авокадо кубиками, смешайте с тунцом и рубленой зеленью.",
   "Заправьте маслом, посолите, поперчите и аккуратно перемешайте."], tags="quick light", mediterranean=True)

R("shrimp_pasta", "Креветки с пастой в сливочном соусе", "🍤", "dinner", ["stove"], 25, 2,
  [("shrimp", 300), ("pasta", 220), ("sour_cream", 150), ("garlic", 10), ("butter", 20), ("cheese", 30), ("salt", 1), ("black_pepper", 0.5), ("greens", 10)],
  ["Отварите пасту до готовности.",
   "Растопите масло, обжарьте чеснок 30 секунд, добавьте креветки и готовьте 3 минуты.",
   "Влейте сметану, посолите, поперчите и прогрейте 2 минуты.",
   "Соедините с пастой, посыпьте сыром и зеленью."])

R("shrimp_rice_veg", "Креветки с рисом и овощами", "🍤", "dinner", ["stove"], 25, 2,
  [("shrimp", 250), ("rice", 150), ("frozen_veg", 300), ("soy_sauce", 30), ("garlic", 10), ("veg_oil", 15)],
  ["Отварите рис, а овощную смесь обжарьте на масле 5–6 минут.",
   "Добавьте креветки и чеснок, готовьте 3 минуты.",
   "Влейте соевый соус, добавьте рис, перемешайте и прогрейте минуту."], tags="light onePan")

R("vegetable_ragout", "Овощное рагу", "🥘", "lunch dinner", ["stove", "multicooker"], 40, 4,
  [("potato", 450), ("zucchini", 250), ("eggplant", 200), ("tomato", 250), ("bell_pepper", 150), ("onion", 150), ("carrot", 100), ("veg_oil", 30), ("garlic", 5), ("greens", 10), ("salt", 2), ("black_pepper", 1), ("water", 200)],
  ["Обжарьте лук с морковью на масле 5 минут.",
   "Добавьте картофель и баклажаны, готовьте 5 минут.",
   "Положите кабачки, перец и помидоры, влейте воду, посолите и поперчите.",
   "Тушите под крышкой 20 минут, добавьте чеснок и зелень."], tags="mealPrep light onePan")

R("pasta_vegetables", "Паста с овощами и томатами", "🍝", "lunch dinner", ["stove"], 30, 3,
  [("pasta", 300), ("canned_tomatoes", 400), ("onion", 100), ("carrot", 80), ("zucchini", 200), ("bell_pepper", 150), ("garlic", 10), ("veg_oil", 25), ("salt", 1.5), ("black_pepper", 1), ("greens", 10)],
  ["Обжарьте лук с морковью 4 минуты, добавьте кабачок и перец, готовьте 5 минут.",
   "Влейте томаты, посолите, поперчите и тушите 7 минут.",
   "Отварите пасту, соедините с соусом, добавьте чеснок и зелень."], tags="light", mediterranean=True)

R("buckwheat_mushrooms", "Гречка с грибами и луком", "🍄", "lunch dinner", ["stove", "multicooker"], 35, 3,
  [("buckwheat", 200), ("mushrooms", 300), ("onion", 120), ("carrot", 80), ("veg_oil", 25), ("salt", 1.5), ("black_pepper", 1), ("greens", 10)],
  ["Отварите гречку до готовности.",
   "Обжарьте лук с морковью 4 минуты, добавьте грибы и готовьте 8 минут.",
   "Соедините гречку с грибами, посолите, поперчите и прогрейте 2 минуты.",
   "Посыпьте зеленью."], tags="mealPrep onePan")

R("potato_pancakes", "Картофельные оладьи со сметаной", "🥔", "lunch dinner", ["stove"], 30, 3,
  [("potato", 700), ("eggs", 2), ("flour", 70), ("onion", 80), ("sour_cream", 120), ("veg_oil", 35), ("salt", 2), ("greens", 10)],
  ["Натрите картофель и лук на крупной тёрке, слегка отожмите.",
   "Добавьте яйца, муку и соль, перемешайте.",
   "Выкладывайте ложкой на разогретую сковороду с маслом и жарьте по 3–4 минуты с каждой стороны.",
   "Подавайте со сметаной и зеленью."], tags="kidFriendly")

R("zucchini_fritters", "Кабачковые оладьи со сметаной", "🥒", "lunch dinner snack", ["stove"], 25, 3,
  [("zucchini", 600), ("eggs", 2), ("flour", 80), ("garlic", 10), ("sour_cream", 120), ("veg_oil", 30), ("salt", 2), ("greens", 10)],
  ["Натрите кабачки, посолите и через 5 минут отожмите лишнюю жидкость.",
   "Добавьте яйца, муку, чеснок и зелень, перемешайте.",
   "Обжарьте оладьи на масле по 3 минуты с каждой стороны.",
   "Подавайте со сметаной."], tags="light")

R("mexican_beans", "Фасоль с овощами и рисом по-мексикански", "🫘", "lunch dinner", ["stove"], 30, 3,
  [("beans_canned", 400), ("canned_tomatoes", 400), ("corn_canned", 170), ("bell_pepper", 200), ("onion", 120), ("garlic", 10), ("veg_oil", 20), ("rice", 180), ("salt", 1.5), ("black_pepper", 1), ("greens", 10)],
  ["Отварите рис до готовности.",
   "Обжарьте лук с перцем и чесноком на масле 5 минут.",
   "Добавьте томаты, фасоль и кукурузу, посолите, поперчите и тушите 10 минут.",
   "Подавайте с рисом, посыпав зеленью."], tags="mealPrep onePan")

R("chickpea_plov", "Плов с нутом и морковью", "🍚", "lunch dinner", ["stove", "multicooker"], 50, 4,
  [("chickpeas", 220), ("rice", 320), ("carrot", 220), ("onion", 160), ("garlic", 15), ("veg_oil", 40), ("salt", 3), ("black_pepper", 1), ("water", 700)],
  ["Замочите нут на ночь (или используйте консервированный).",
   "Обжарьте лук с морковью соломкой на масле 7 минут, добавьте нут.",
   "Всыпьте промытый рис, разровняйте, влейте воду с солью и специями, положите чеснок.",
   "Готовьте под крышкой на маленьком огне 25 минут (нуту из банки хватит 15 минут)."], tags="mealPrep onePan")

R("lentil_dal", "Чечевичный дал с рисом", "🍛", "lunch dinner", ["stove", "multicooker"], 35, 3,
  [("lentils", 220), ("rice", 180), ("onion", 120), ("tomato", 200), ("garlic", 15), ("veg_oil", 20), ("salt", 1.5), ("black_pepper", 1), ("water", 550), ("greens", 10)],
  ["Промойте чечевицу, залейте водой и варите 20 минут до мягкости.",
   "Обжарьте лук с чесноком, добавьте нарезанные помидоры и тушите 5 минут.",
   "Соедините с чечевицей, посолите, поперчите и прогрейте 3 минуты.",
   "Отварите рис и подавайте с далом, посыпав зеленью."], tags="mealPrep onePan", extra_dislikes="spicy")

R("oven_veg_rice", "Овощи с рисом в духовке", "🍚", "lunch dinner", ["oven"], 55, 4,
  [("rice", 200), ("zucchini", 250), ("eggplant", 200), ("bell_pepper", 200), ("tomato", 250), ("onion", 100), ("carrot", 100), ("garlic", 10), ("veg_oil", 30), ("salt", 2), ("black_pepper", 1), ("water", 500), ("greens", 10)],
  ["Нарежьте овощи крупными кубиками, смешайте с промытым рисом.",
   "Выложите в форму, посолите, поперчите, добавьте чеснок и масло, влейте горячую воду.",
   "Накройте фольгой и запекайте 35 минут при 190 °C.",
   "Снимите фольгу, запекайте ещё 10 минут и посыпьте зеленью."], tags="mealPrep light")

R("lazy_cabbage_rolls", "Ленивые голубцы", "🥬", "lunch dinner", ["stove", "oven", "multicooker"], 50, 4,
  [("cabbage", 500), ("rice", 180), ("carrot", 120), ("onion", 120), ("tomato_paste", 50), ("sour_cream", 120), ("veg_oil", 25), ("eggs", 1), ("salt", 2), ("black_pepper", 1), ("water", 450), ("greens", 10)],
  ["Нашинкуйте капусту, смешайте с отварным рисом, тёртой морковью, луком, яйцом, солью и перцем.",
   "Сформируйте биточки и обжарьте на масле по 2 минуты с каждой стороны.",
   "Смешайте томатную пасту, сметану и воду, залейте голубцы.",
   "Тушите под крышкой 25 минут на маленьком огне, посыпьте зеленью."], tags="mealPrep")

R("mac_cheese", "Макароны с сыром", "🍝", "lunch dinner", ["stove"], 20, 2,
  [("pasta", 250), ("cheese", 120), ("milk", 120), ("butter", 25), ("garlic", 5), ("salt", 1), ("greens", 5)],
  ["Отварите макароны в подсоленной воде.",
   "В сотейнике растопите масло, влейте молоко и добавьте тёртый сыр.",
   "Помешивайте, пока соус не станет гладким, добавьте чеснок.",
   "Соедините с макаронами и посыпьте зеленью."], tags="kidFriendly")

R("lavash_pizza", "Пицца на лаваше с сыром и помидорами", "🍕", "lunch dinner snack", ["oven"], 15, 2,
  [("lavash", 150), ("cheese", 120), ("tomato", 200), ("tomato_sauce_homemade", 80), ("olives", 50), ("greens", 5)],
  ["Смажьте лаваш томатным соусом.",
   "Выложите кружочки помидоров, оливки и тёртый сыр.",
   "Запекайте 8–10 минут при 220 °C до расплавления сыра. Посыпьте зеленью."], tags="kidFriendly")

R("rice_veg_egg", "Рис с овощами и яйцом", "🍚", "lunch dinner", ["stove"], 20, 2,
  [("rice", 180), ("eggs", 3), ("frozen_veg", 300), ("onion", 80), ("soy_sauce", 30), ("veg_oil", 15)],
  ["Отварите рис, а овощную смесь обжарьте с луком на масле 6 минут.",
   "Сдвиньте овощи к краю, влейте яйца и быстро размешайте лопаткой.",
   "Добавьте рис и соевый соус, прогрейте 2 минуты."], tags="onePan")

R("mediterranean_bean_salad", "Средиземноморский салат с фасолью и сыром", "🥗", "lunch dinner", [], 15, 2,
  [("beans_canned", 250), ("tomato", 250), ("cucumber", 200), ("bell_pepper", 150), ("olives", 80), ("cheese", 80), ("veg_oil", 25), ("greens", 10), ("salt", 1)],
  ["Нарежьте овощи крупными кубиками, сложите в салатник.",
   "Добавьте фасоль, оливки и кубики сыра.",
   "Заправьте маслом, посолите, посыпьте зеленью и аккуратно перемешайте."], tags="light", mediterranean=True)

R("vinaigrette", "Салат «Винегрет» с солёными огурцами", "🥗", "lunch dinner", [], 30, 3,
  [("potato", 300), ("beetroot", 250), ("carrot", 150), ("pickles_homemade", 150), ("onion", 60), ("veg_oil", 25), ("salt", 1), ("greens", 5)],
  ["Отваренные заранее овощи нарежьте кубиками.",
   "Добавьте нарезанные солёные огурцы и лук.",
   "Заправьте маслом, посолите и перемешайте. Дайте настояться 10 минут."], tags="light")

R("sauerkraut_apple_salad", "Салат из квашеной капусты с яблоком", "🥗", "lunch dinner snack", [], 10, 2,
  [("sauerkraut_homemade", 300), ("apple", 150), ("onion", 40), ("veg_oil", 20), ("sugar", 5), ("greens", 5)],
  ["Нарежьте яблоко и лук тонкими ломтиками.",
   "Смешайте с квашеной капустой, заправьте маслом и сахаром.",
   "Посыпьте зеленью и дайте постоять 5 минут."], tags="light")

R("stewed_cabbage_mushrooms", "Тушёная капуста с грибами", "🥬", "lunch dinner", ["stove", "multicooker"], 40, 4,
  [("cabbage", 700), ("mushrooms", 250), ("onion", 120), ("carrot", 100), ("tomato_paste", 40), ("veg_oil", 25), ("salt", 2), ("black_pepper", 1), ("water", 250), ("greens", 10)],
  ["Обжарьте лук с морковью на масле 5 минут.",
   "Добавьте грибы и готовьте ещё 6 минут.",
   "Положите нашинкованную капусту, томатную пасту, влейте воду, посолите и поперчите.",
   "Тушите под крышкой 20 минут, посыпьте зеленью."], tags="mealPrep onePan")

R("potato_mushrooms_cream", "Картофель с грибами в сметане", "🥔", "dinner", ["stove"], 40, 3,
  [("potato", 700), ("mushrooms", 300), ("onion", 120), ("sour_cream", 150), ("butter", 20), ("garlic", 5), ("salt", 2), ("black_pepper", 1), ("greens", 10)],
  ["Обжарьте грибы с луком на сливочном масле до румяности.",
   "Добавьте нарезанный картофель, влейте полстакана воды и тушите под крышкой 20 минут.",
   "Введите сметану с чесноком, посолите, поперчите и прогрейте 3 минуты.",
   "Посыпьте зеленью."], tags="mealPrep onePan")

R("chicken_burger_lavash", "Куриный бургер на лаваше", "🍔", "lunch dinner", ["stove"], 20, 2,
  [("chicken_fillet", 300), ("lavash", 150), ("tomato", 150), ("cucumber", 100), ("cheese", 60), ("mayonnaise", 40), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Отбейте филе, посолите и поперчите, обжарьте на масле по 4 минуты с каждой стороны.",
   "Лаваш смажьте майонезом, выложите сыр, овощи и курицу.",
   "Заверните плотным рулетом и разрежьте пополам. Обжарьте рулет на сухой сковороде 2 минуты для хруста."], tags="kidFriendly", extra_dislikes="")

R("chicken_shawarma", "Шаурма с курицей и овощами", "🌯", "lunch dinner", ["stove"], 20, 2,
  [("chicken_fillet", 350), ("lavash", 200), ("cabbage", 150), ("tomato", 150), ("cucumber", 150), ("mayonnaise", 40), ("sour_cream", 40), ("garlic", 5), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте полоски курицы на масле 7–8 минут, посолите и поперчите.",
   "Смешайте майонез, сметану и измельчённый чеснок.",
   "Смажьте лаваш соусом, выложите капусту, овощи и курицу, заверните рулетом.",
   "Подрумяньте шаурму на сухой сковороде по 1–2 минуты с каждой стороны."], tags="kidFriendly")

R("sausages_mash", "Сосиски с картофельным пюре", "🌭", "lunch dinner", ["stove"], 25, 3,
  [("sausages", 350), ("potato", 700), ("milk", 100), ("butter", 30), ("salt", 2), ("greens", 10)],
  ["Отварите картофель в подсоленной воде 20 минут и разомните с молоком и маслом.",
   "Обжарьте сосиски на сухой сковороде 5–6 минут, часто переворачивая.",
   "Подавайте с пюре и зеленью."], tags="kidFriendly")

# ============================== ITALIAN (new) ===============================
R("italian_frittata_veg", "Фриттата с овощами и сыром", "🍳", "breakfast", ["stove", "oven"], 20, 2,
  [("eggs", 4), ("mozzarella", 80), ("bell_pepper", 100), ("tomato", 100), ("greens", 10), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Взбейте яйца с солью и перцем, добавьте нарезанные томаты и перец.", "Обжарьте овощи 3 минуты на сковороде, залейте яйцами.", "Посыпьте моцареллой и готовьте под крышкой 7 минут до расплавления сыра."],
  tags="light", cuisines="italian")
R("italian_ricotta_toast", "Тост с творогом, томатами и зеленью", "🍞", "breakfast snack", ["toaster"], 7, 1,
  [("bread_sliced", 70), ("cottage_cheese", 100), ("tomato", 80), ("greens", 5), ("veg_oil", 5), ("salt", 1)],
  ["Подсушите хлеб в тостере.", "Смешайте творог с солью и рубленой зеленью.", "Выложите творог на тост, сверху положите кружочки томата."],
  tags="quick", cuisines="italian homemade")
R("italian_omelette_mozzarella", "Омлет с моцареллой и томатами", "🍳", "breakfast", ["stove"], 10, 1,
  [("eggs", 3), ("mozzarella", 60), ("tomato", 80), ("greens", 5), ("butter", 5), ("salt", 1)],
  ["Взбейте яйца с солью, нарежьте томат.", "Растопите масло на сковороде, залейте яйца и готовьте 3 минуты.", "Добавьте моцареллу, томаты и зелень, сложите омлет пополам."],
  tags="quick", cuisines="italian")
R("italian_bruschetta_egg", "Брускетта с яйцом и томатами", "🥖", "breakfast snack", ["toaster", "stove"], 10, 2,
  [("bread_sliced", 140), ("eggs", 2), ("tomato", 120), ("butter", 10), ("greens", 5), ("salt", 1)],
  ["Подсушите ломтики хлеба в тостере.", "Сварите яйца всмятку или пожарьте глазунью 3 минуты.", "На хлеб положите томаты, яйцо и зелень."],
  cuisines="italian")
R("italian_bruschetta_classic", "Брускетта с томатами и чесноком", "🍅", "snack", ["toaster"], 10, 2,
  [("bread_sliced", 140), ("tomato", 150), ("garlic", 5), ("greens", 5), ("veg_oil", 10), ("salt", 1)],
  ["Подсушите хлеб в тостере и натрите чесноком.", "Нарежьте томаты кубиком, смешайте с маслом, солью и зеленью.", "Выложите томаты на хлеб и подавайте сразу."],
  tags="quick", cuisines="italian")
R("italian_caprese", "Капрезе с моцареллой и томатами", "🍅", "snack", [], 8, 2,
  [("mozzarella", 120), ("tomato", 150), ("greens", 5), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Нарежьте моцареллу и томаты кружочками.", "Выложите на тарелку, чередуя сыр и томаты.", "Полейте маслом, посыпьте солью, перцем и зеленью."],
  tags="quick", cuisines="italian mediterranean")
R("italian_mozzarella_lavash_roll", "Ролл с моцареллой и томатами", "🌯", "snack", [], 7, 1,
  [("lavash", 60), ("mozzarella", 60), ("tomato", 80), ("greens", 5)],
  ["Нарежьте томат и моцареллу тонкими ломтиками.", "Разложите на лаваш, посыпьте зеленью и сверните рулетом."],
  tags="quick", cuisines="italian homemade")
R("italian_cheese_olives_plate", "Тарелка с сыром, оливками и помидорами", "🫒", "snack", [], 5, 1,
  [("cheese", 50), ("olives", 40), ("tomato", 100), ("greens", 5), ("veg_oil", 5)],
  ["Нарежьте сыр и томаты.", "Разложите на тарелке с оливками, полейте маслом и посыпьте зеленью."],
  tags="quick light", cuisines="italian mediterranean")
R("italian_tomato_soup_pasta", "Томатный суп с пастой и моцареллой", "🍲", "lunch dinner", ["stove"], 25, 2,
  [("canned_tomatoes", 400), ("pasta", 80), ("onion", 80), ("garlic", 10), ("mozzarella", 60), ("veg_oil", 10), ("water", 500), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте лук с чесноком 3 минуты, добавьте томаты и воду.", "Доведите до кипения, всыпьте пасту и варите 10 минут.", "Разлейте по тарелкам, посыпьте моцареллой и перцем."],
  cuisines="italian")
R("italian_pasta_tuna", "Паста с тунцом и томатами", "🍝", "lunch dinner", ["stove"], 20, 2,
  [("pasta", 160), ("canned_tuna", 185), ("canned_tomatoes", 200), ("onion", 70), ("garlic", 5), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Отварите пасту до готовности.", "Обжарьте лук с чесноком, добавьте томаты и тунец, потушите 5 минут.", "Смешайте с пастой, посолите и поперчите."],
  cuisines="italian")
R("italian_mushroom_risotto", "Ризотто с грибами и сыром", "🍚", "lunch dinner", ["stove"], 30, 2,
  [("rice", 160), ("mushrooms", 200), ("onion", 80), ("butter", 20), ("cheese", 60), ("water", 600), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте лук и грибы на масле 7 минут.", "Добавьте рис и подливайте воду порциями, помешивая 18 минут.", "Снимите с огня, вмешайте сыр, посолите и поперчите."],
  tags="kidFriendly", cuisines="italian")
R("italian_mozzarella_chicken", "Куриное филе с моцареллой и томатами", "🍗", "lunch dinner", ["oven", "stove"], 30, 2,
  [("chicken_fillet", 300), ("mozzarella", 100), ("tomato", 150), ("garlic", 10), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте филе с двух сторон по 4 минуты, посолите и поперчите.", "Выложите в форму, сверху положите томаты и моцареллу.", "Запекайте 12 минут при 190 °C."],
  cuisines="italian")
R("italian_lasagna_lavash", "Лазанья на лаваше", "🧀", "lunch dinner", ["oven"], 35, 2,
  [("lavash", 100), ("minced_meat", 250), ("canned_tomatoes", 200), ("onion", 70), ("garlic", 5), ("mozzarella", 100), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте лук с чесноком и фаршем, добавьте томаты и тушите 10 минут.", "Слоями уложите в форму лаваш и фарш с соусом.", "Посыпьте моцареллой и запекайте 15 минут при 190 °C."],
  tags="kidFriendly", cuisines="italian")
R("italian_minestrone", "Суп минестроне с фасолью и пастой", "🍲", "lunch dinner", ["stove"], 30, 2,
  [("beans_canned", 200), ("pasta", 60), ("tomato", 100), ("carrot", 70), ("onion", 70), ("potato", 100), ("garlic", 5), ("veg_oil", 10), ("water", 600), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте лук, морковь и чеснок 5 минут.", "Добавьте картофель, томаты, фасоль и воду, варите 15 минут.", "Всыпьте пасту и готовьте ещё 7 минут, посолите и поперчите."],
  cuisines="italian mediterranean")
R("italian_zucchini_pasta", "Паста с кабачками и моцареллой", "🍝", "lunch dinner", ["stove"], 20, 2,
  [("pasta", 160), ("zucchini", 200), ("garlic", 10), ("mozzarella", 80), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Отварите пасту.", "Обжарьте кабачки с чесноком 5 минут на масле.", "Смешайте с пастой, добавьте моцареллу и прогрейте минуту."],
  cuisines="italian")
R("italian_eggs_baked", "Яйца, запечённые с томатами", "🍳", "breakfast lunch", ["oven"], 25, 2,
  [("eggs", 4), ("canned_tomatoes", 200), ("mozzarella", 60), ("onion", 60), ("greens", 5), ("veg_oil", 10), ("salt", 1)],
  ["Обжарьте лук 3 минуты, добавьте томаты и потушите 5 минут.", "Переложите в форму, сделайте углубления и разбейте яйца.", "Посыпьте моцареллой и запекайте 10 минут при 190 °C, подавайте с зеленью."],
  cuisines="italian")

# ============================ MEDITERRANEAN (new) ===========================
R("med_yogurt_cucumber_toast", "Тост с йогуртом, огурцом и укропом", "🥒", "breakfast snack", ["toaster"], 7, 2,
  [("bread_sliced", 140), ("yogurt", 100), ("cucumber", 100), ("greens", 10), ("salt", 1), ("veg_oil", 5)],
  ["Подсушите хлеб в тостере.", "Намажьте йогуртом, сверху выложите тонкие ломтики огурца.", "Посыпьте зеленью, солью и сбрызните маслом."],
  tags="quick", cuisines="mediterranean")
R("med_feta_omelette", "Омлет с фетой и томатами", "🍳", "breakfast", ["stove"], 10, 2,
  [("eggs", 4), ("feta", 60), ("tomato", 100), ("greens", 10), ("veg_oil", 10), ("salt", 1)],
  ["Взбейте яйца с солью, раскрошите фету.", "На разогретой сковороде обжарьте томаты минуту, залейте яйцами.", "Посыпьте фетой и зеленью, готовьте под крышкой 5 минут."],
  cuisines="mediterranean")
R("med_bulgur_breakfast", "Тёплый булгур с томатами и фетой", "🥗", "breakfast lunch", ["stove"], 20, 2,
  [("bulgur", 120), ("tomato", 150), ("cucumber", 100), ("feta", 60), ("olives", 30), ("veg_oil", 10), ("greens", 5), ("salt", 1)],
  ["Залейте булгур кипятком на 15 минут или отварите до готовности.", "Нарежьте томаты, огурец и фету, добавьте оливки.", "Смешайте с булгуром, полейте маслом и посыпьте зеленью."],
  cuisines="mediterranean")
R("med_cucumber_feta_bites", "Огуречные лодочки с фетой и зеленью", "🥒", "snack", [], 8, 2,
  [("cucumber", 200), ("feta", 80), ("yogurt", 30), ("greens", 10), ("garlic", 3), ("salt", 1)],
  ["Разрежьте огурец вдоль на половинки и выньте ложкой середину.", "Разомните фету с йогуртом, чесноком и зеленью.", "Наполните огуречные лодочки начинкой."],
  tags="quick light", cuisines="mediterranean")
R("med_tomato_feta_salad", "Салат из томатов с фетой", "🍅", "snack lunch", [], 8, 2,
  [("tomato", 200), ("feta", 70), ("onion", 30), ("olives", 30), ("veg_oil", 10), ("greens", 5), ("salt", 1)],
  ["Нарежьте томаты крупными дольками, лук — тонкими перьями.", "Добавьте фету и оливки.", "Полейте маслом, посыпьте зеленью и солью."],
  tags="quick light", cuisines="mediterranean")
R("med_yogurt_cucumber_dip", "Йогуртовый соус с огурцом и чесноком", "🥣", "snack", [], 8, 2,
  [("yogurt", 150), ("cucumber", 100), ("garlic", 5), ("greens", 10), ("veg_oil", 5), ("salt", 1)],
  ["Натрите огурец на тёрке и слегка отожмите.", "Смешайте с йогуртом, давленым чесноком, зеленью и солью.", "Сбрызните маслом и подавайте с лавашом или овощами."],
  tags="quick light", cuisines="mediterranean middle_east")
R("med_olives_lavash", "Лаваш с оливками и фетой", "🫓", "snack", [], 7, 2,
  [("lavash", 100), ("feta", 80), ("olives", 50), ("tomato", 80), ("greens", 5)],
  ["Нарежьте фету и томаты, оливки — кружочками.", "Разложите на лаваш, посыпьте зеленью и сверните конвертом."],
  tags="quick", cuisines="mediterranean")
R("med_tabbouleh", "Салат табуле с булгуром и зеленью", "🥗", "lunch dinner snack", [], 20, 2,
  [("bulgur", 120), ("tomato", 150), ("cucumber", 120), ("greens", 20), ("onion", 30), ("veg_oil", 15), ("salt", 1), ("black_pepper", 0.5)],
  ["Залейте булгур кипятком на 15 минут и остудите.", "Мелко нарежьте томаты, огурец, лук и зелень.", "Смешайте с булгуром, заправьте маслом, солью и перцем."],
  tags="light", cuisines="mediterranean middle_east")
R("med_baked_cod_feta", "Треска, запечённая с фетой и томатами", "🐟", "lunch dinner", ["oven"], 30, 2,
  [("cod", 300), ("tomato", 150), ("feta", 80), ("onion", 60), ("garlic", 5), ("veg_oil", 10), ("greens", 5), ("salt", 1)],
  ["Выложите рыбу в форму, вокруг разложите томаты и лук.", "Посыпьте фетой, чесноком и полейте маслом.", "Запекайте 20 минут при 190 °C, подавайте с зеленью."],
  cuisines="mediterranean")
R("med_chickpeas_feta", "Нут с томатами и фетой", "🫘", "lunch dinner", ["stove"], 40, 2,
  [("chickpeas", 120), ("canned_tomatoes", 200), ("onion", 70), ("garlic", 5), ("feta", 70), ("veg_oil", 10), ("water", 300), ("salt", 1)],
  ["Замочите нут заранее, затем варите 30 минут до мягкости.", "Обжарьте лук с чесноком, добавьте томаты и нут, тушите 10 минут.", "Посолите, разложите по тарелкам и посыпьте фетой."],
  tags="mealPrep", cuisines="mediterranean middle_east")
R("med_shrimp_feta", "Креветки с томатами и фетой", "🍤", "lunch dinner", ["stove"], 20, 2,
  [("shrimp", 200), ("tomato", 200), ("feta", 60), ("garlic", 5), ("olives", 30), ("veg_oil", 10), ("greens", 5), ("salt", 1)],
  ["Обжарьте чеснок 1 минуту, добавьте креветки и томаты.", "Готовьте 5–7 минут, пока креветки не станут розовыми.", "Добавьте оливки и фету, посыпьте зеленью."],
  cuisines="mediterranean")
R("med_chicken_bulgur", "Курица с булгуром и овощами", "🍗", "lunch dinner", ["stove"], 30, 2,
  [("chicken_fillet", 250), ("bulgur", 120), ("tomato", 100), ("cucumber", 100), ("onion", 60), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте курицу кусочками с луком до готовности.", "Отварите булгур до готовности.", "Смешайте с томатами и огурцом, заправьте маслом и специями."],
  cuisines="mediterranean homemade")
R("med_pollock_olives", "Минтай с оливками и томатами", "🐟", "lunch dinner", ["oven", "stove"], 25, 2,
  [("pollock", 300), ("canned_tomatoes", 200), ("olives", 50), ("onion", 60), ("garlic", 5), ("veg_oil", 10), ("greens", 5), ("salt", 1)],
  ["Выложите филе минтая в форму.", "Смешайте томаты с луком, чесноком и оливками, полейте рыбу.", "Запекайте 18 минут при 190 °C, посыпьте зеленью."],
  cuisines="mediterranean")
R("med_zucchini_feta_bake", "Кабачки, запечённые с фетой", "🥒", "lunch dinner snack", ["oven"], 30, 2,
  [("zucchini", 300), ("feta", 100), ("eggs", 2), ("tomato", 100), ("greens", 10), ("veg_oil", 10), ("salt", 1)],
  ["Нарежьте кабачки и томаты кружочками, выложите в форму.", "Взбейте яйца с фетой и зеленью, залейте овощи.", "Запекайте 20 минут при 190 °C."],
  cuisines="mediterranean")
R("med_bean_soup", "Фасолевый суп по-средиземноморски", "🍲", "lunch dinner", ["stove"], 30, 2,
  [("beans_canned", 250), ("tomato", 100), ("carrot", 70), ("onion", 70), ("garlic", 5), ("bulgur", 40), ("veg_oil", 10), ("water", 600), ("salt", 1), ("greens", 5)],
  ["Обжарьте лук, морковь и чеснок 5 минут.", "Добавьте томаты, фасоль, булгур и воду, варите 15 минут.", "Посолите, дайте настояться 5 минут и посыпьте зеленью."],
  cuisines="mediterranean")

# ================================ ASIAN (new) ================================
R("asian_rice_porridge_egg", "Рисовая каша с яйцом и зеленью", "🍚", "breakfast", ["stove"], 20, 2,
  [("rice", 120), ("water", 500), ("eggs", 2), ("soy_sauce", 10), ("greens", 10), ("ginger", 5), ("salt", 1)],
  ["Промойте рис и варите на воде 15 минут до мягкости.", "Добавьте тёртый имбирь и соевый соус, посолите.", "Разложите по мискам, сверху положите яйцо и зелень."],
  tags="light", cuisines="asian")
R("asian_scrambled_eggs_tomato", "Яичница с томатами и соевым соусом", "🍳", "breakfast", ["stove"], 10, 2,
  [("eggs", 4), ("tomato", 200), ("onion", 60), ("soy_sauce", 10), ("veg_oil", 10), ("greens", 5)],
  ["Обжарьте лук и томаты 3 минуты на масле.", "Влейте взбитые яйца с соевым соусом, помешивайте до готовности.", "Посыпьте зеленью."],
  tags="quick", cuisines="asian")
R("asian_noodles_breakfast", "Рисовая лапша с яйцом и овощами", "🍜", "breakfast lunch", ["stove"], 15, 2,
  [("rice_noodles", 120), ("eggs", 2), ("carrot", 80), ("bell_pepper", 100), ("soy_sauce", 15), ("veg_oil", 10), ("greens", 5)],
  ["Залейте рисовую лапшу кипятком на 5 минут и слейте воду.", "Обжарьте овощи 3 минуты, добавьте лапшу и соевый соус.", "Вбейте яйца, перемешайте до готовности и посыпьте зеленью."],
  tags="quick", cuisines="asian")
R("asian_banana_coconut_oats", "Овсянка на кокосовом молоке с бананом", "🥥", "breakfast", ["stove"], 12, 1,
  [("oatmeal", 60), ("coconut_milk", 200), ("banana", 100), ("sesame", 5), ("honey", 10)],
  ["Доведите кокосовое молоко до кипения.", "Всыпьте овсянку и варите 5–7 минут, помешивая.", "Добавьте банан, мёд и посыпьте кунжутом."],
  tags="kidFriendly", cuisines="asian homemade")
R("asian_cucumber_sesame_salad", "Салат из огурцов с кунжутом", "🥒", "snack lunch", [], 8, 2,
  [("cucumber", 250), ("sesame", 10), ("soy_sauce", 10), ("veg_oil", 5), ("garlic", 3)],
  ["Нарежьте огурцы тонкой соломкой.", "Заправьте соевым соусом, маслом и чесноком.", "Посыпьте кунжутом и дайте постоять 5 минут."],
  tags="quick light", cuisines="asian")
R("asian_carrot_sesame_salad", "Морковь с кунжутным соусом", "🥕", "snack", [], 10, 2,
  [("carrot", 200), ("sesame", 10), ("soy_sauce", 10), ("honey", 5), ("veg_oil", 5), ("garlic", 2)],
  ["Натрите морковь на крупной тёрке.", "Смешайте соевый соус, мёд, масло и чеснок.", "Полейте морковь соусом и посыпьте кунжутом."],
  tags="quick light", cuisines="asian")
R("asian_avocado_soy_toast", "Тост с авокадо и кунжутом", "🥑", "snack breakfast", ["toaster"], 8, 1,
  [("bread_sliced", 70), ("avocado", 0.5), ("soy_sauce", 8), ("sesame", 5), ("greens", 3)],
  ["Подсушите хлеб в тостере.", "Разомните авокадо с соевым соусом.", "Намажьте на тост и посыпьте кунжутом и зеленью."],
  tags="quick", cuisines="asian homemade")
R("asian_rice_noodle_salad", "Тёплый салат с рисовой лапшой и овощами", "🥗", "snack lunch", ["stove"], 15, 2,
  [("rice_noodles", 100), ("cucumber", 100), ("carrot", 80), ("bell_pepper", 80), ("soy_sauce", 15), ("sesame", 8), ("veg_oil", 8)],
  ["Отварите рисовую лапшу 4 минуты и промойте.", "Нарежьте овощи соломкой.", "Смешайте с лапшой, заправьте соевым соусом и маслом, посыпьте кунжутом."],
  tags="quick", cuisines="asian")
R("asian_chicken_coconut_curry", "Курица в кокосовом карри с рисом", "🍛", "lunch dinner", ["stove"], 30, 3,
  [("chicken_fillet", 350), ("coconut_milk", 300), ("curry_powder", 10), ("rice", 180), ("onion", 80), ("garlic", 5), ("ginger", 10), ("veg_oil", 10), ("salt", 1)],
  ["Обжарьте лук, чеснок и имбирь 3 минуты.", "Добавьте курицу, карри и кокосовое молоко, тушите 15 минут.", "Подавайте с отварным рисом."],
  tags="mealPrep", cuisines="asian")
R("asian_veg_coconut_curry", "Овощное карри с кокосовым молоком", "🍛", "lunch dinner", ["stove"], 30, 2,
  [("coconut_milk", 250), ("curry_powder", 10), ("chickpeas", 100), ("potato", 150), ("carrot", 100), ("bell_pepper", 100), ("onion", 70), ("rice", 120), ("veg_oil", 10), ("salt", 1)],
  ["Замочите нут заранее или используйте отварной.", "Обжарьте лук с карри, добавьте овощи и кокосовое молоко.", "Тушите 20 минут до готовности, подавайте с рисом."],
  tags="mealPrep", cuisines="asian")
R("asian_noodles_veg_stir_fry", "Рисовая лапша с овощами и соевым соусом", "🍜", "lunch dinner", ["stove"], 20, 2,
  [("rice_noodles", 150), ("carrot", 80), ("bell_pepper", 100), ("cabbage", 150), ("onion", 60), ("soy_sauce", 20), ("ginger", 5), ("veg_oil", 10), ("sesame", 5)],
  ["Отварите рисовую лапшу 4 минуты и слейте воду.", "Обжарьте овощи с имбирём 5 минут на сильном огне.", "Добавьте лапшу и соевый соус, прогрейте и посыпьте кунжутом."],
  tags="quick", cuisines="asian")
R("asian_chicken_noodles", "Лапша с курицей и овощами", "🍜", "lunch dinner", ["stove"], 25, 3,
  [("rice_noodles", 180), ("chicken_fillet", 300), ("carrot", 80), ("cucumber", 100), ("soy_sauce", 20), ("sesame", 8), ("veg_oil", 10), ("ginger", 5), ("garlic", 5)],
  ["Отварите лапшу и промойте.", "Обжарьте курицу с имбирём и чесноком 7 минут.", "Добавьте овощи и лапшу, влейте соевый соус и посыпьте кунжутом."],
  cuisines="asian")
R("asian_pork_rice_veggie", "Свинина с рисом и овощами", "🍚", "lunch dinner", ["stove"], 25, 2,
  [("pork_neck", 250), ("rice", 150), ("carrot", 80), ("onion", 70), ("bell_pepper", 80), ("soy_sauce", 15), ("veg_oil", 10), ("ginger", 5)],
  ["Отварите рис.", "Обжарьте свинину с имбирём 7 минут, добавьте овощи.", "Влейте соевый соус и подавайте с рисом."],
  cuisines="asian homemade")
R("asian_fish_soy_ginger", "Минтай с соево-имбирным соусом и рисом", "🐟", "lunch dinner", ["stove"], 25, 2,
  [("pollock", 300), ("rice", 150), ("soy_sauce", 15), ("ginger", 8), ("garlic", 5), ("veg_oil", 10), ("greens", 5)],
  ["Отварите рис.", "Обжарьте минтай с двух сторон до готовности.", "Добавьте соевый соус, имбирь и чеснок, прогрейте минуту и посыпьте зеленью."],
  cuisines="asian")
R("asian_lentil_curry", "Чечевица в кокосовом карри", "🍛", "lunch dinner", ["stove"], 30, 2,
  [("lentils", 150), ("coconut_milk", 250), ("curry_powder", 10), ("onion", 70), ("tomato", 150), ("rice", 120), ("veg_oil", 10), ("salt", 1), ("greens", 5)],
  ["Обжарьте лук с карри 2 минуты, добавьте чечевицу, томаты и кокосовое молоко.", "Варите 20 минут до мягкости чечевицы.", "Подавайте с рисом, посыпав зеленью."],
  cuisines="asian")
R("asian_shrimp_noodles", "Креветки с рисовой лапшой", "🍤", "lunch dinner", ["stove"], 20, 2,
  [("shrimp", 200), ("rice_noodles", 150), ("carrot", 60), ("bell_pepper", 100), ("soy_sauce", 15), ("ginger", 5), ("veg_oil", 10), ("sesame", 5)],
  ["Отварите рисовую лапшу.", "Обжарьте креветки с имбирём 3 минуты, добавьте овощи.", "Смешайте с лапшой, влейте соевый соус и посыпьте кунжутом."],
  cuisines="asian")
R("asian_cabbage_mushrooms_soy", "Капуста с грибами и соевым соусом", "🥬", "lunch dinner", ["stove"], 20, 2,
  [("cabbage", 300), ("mushrooms", 200), ("carrot", 80), ("soy_sauce", 15), ("ginger", 5), ("veg_oil", 10), ("sesame", 5)],
  ["Нашинкуйте капусту, нарежьте грибы и морковь.", "Обжарьте грибы с имбирём 4 минуты, добавьте овощи.", "Готовьте 7 минут, влейте соевый соус и посыпьте кунжутом."],
  tags="light", cuisines="asian")
R("asian_rice_egg_veg", "Жареный рис с яйцом и овощами", "🍚", "lunch dinner", ["stove"], 20, 2,
  [("rice", 180), ("eggs", 2), ("carrot", 80), ("onion", 60), ("soy_sauce", 15), ("veg_oil", 10), ("greens", 5)],
  ["Отварите рис заранее и охладите.", "Обжарьте лук с морковью, добавьте рис и соевый соус.", "Вбейте яйца, перемешайте и посыпьте зеленью."],
  tags="quick", cuisines="asian homemade")

# ============================== GEORGIAN (new) ==============================
R("georgian_egg_feta_omelette", "Омлет по-грузински с фетой и зеленью", "🍳", "breakfast", ["stove"], 12, 2,
  [("eggs", 4), ("feta", 70), ("tomato", 100), ("greens", 15), ("butter", 10), ("black_pepper", 0.5)],
  ["Взбейте яйца, добавьте нарезанные томаты и зелень.", "Растопите масло на сковороде и вылейте яйца.", "Посыпьте фетой, готовьте под крышкой 4 минуты."],
  cuisines="georgian")
R("georgian_khachapuri_lavash", "Хачапури на лаваше", "🫓", "breakfast snack", ["oven", "stove"], 20, 2,
  [("lavash", 150), ("mozzarella", 120), ("cottage_cheese", 100), ("eggs", 1), ("butter", 15), ("greens", 5)],
  ["Смешайте тёртую моцареллу, творог, яйцо и зелень.", "Выложите начинку на лаваш и заверните края.", "Запекайте 10 минут при 190 °C и смажьте маслом."],
  tags="kidFriendly", cuisines="georgian")
R("georgian_yogurt_walnut_bowl", "Йогурт с орехами и мёдом по-грузински", "🍯", "breakfast snack", [], 5, 1,
  [("yogurt", 180), ("walnuts", 20), ("honey", 10), ("sesame", 5)],
  ["Выложите йогурт в миску.", "Посыпьте рублеными орехами и кунжутом.", "Полейте мёдом."],
  tags="quick", cuisines="georgian")
R("georgian_lavash_bean_roll", "Лаваш с фасолью и орехами", "🌯", "snack lunch", [], 10, 2,
  [("lavash", 120), ("beans_canned", 150), ("walnuts", 30), ("garlic", 5), ("greens", 10), ("veg_oil", 8), ("salt", 1)],
  ["Разомните фасоль с орехами, чесноком и зеленью.", "Добавьте масло и соль, перемешайте.", "Намажьте на лаваш и сверните рулетом, нарежьте порциями."],
  tags="quick", cuisines="georgian")
R("georgian_eggplant_walnut_rolls", "Баклажаны с ореховой начинкой", "🍆", "snack lunch", ["stove"], 25, 2,
  [("eggplant", 300), ("walnuts", 60), ("garlic", 5), ("greens", 10), ("veg_oil", 15), ("salt", 1)],
  ["Нарежьте баклажаны вдоль полосками и обжарьте до мягкости.", "Разомните орехи с чесноком и зеленью.", "Намажьте на баклажаны и сверните рулетиками."],
  cuisines="georgian")
R("georgian_feta_herb_lavash", "Лаваш с фетой и зеленью", "🫓", "snack", [], 6, 2,
  [("lavash", 100), ("feta", 100), ("greens", 15), ("yogurt", 30)],
  ["Разомните фету с йогуртом и рубленой зеленью.", "Намажьте на лаваш и сверните рулетом."],
  tags="quick", cuisines="georgian")
R("georgian_walnut_bean_pate", "Паштет из фасоли с орехами", "🥣", "snack", [], 10, 2,
  [("beans_canned", 200), ("walnuts", 40), ("garlic", 5), ("veg_oil", 10), ("greens", 5), ("salt", 1)],
  ["Пробейте фасоль блендером с орехами и чесноком.", "Добавьте масло, соль и зелень, перемешайте."],
  tags="quick light", cuisines="georgian")
R("georgian_chicken_walnut_sauce", "Курица в ореховом соусе", "🍗", "lunch dinner", ["stove"], 30, 3,
  [("chicken_fillet", 350), ("walnuts", 80), ("onion", 80), ("garlic", 5), ("greens", 15), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте курицу кусочками с луком до готовности.", "Растолките орехи с чесноком и небольшим количеством воды.", "Добавьте ореховую массу к курице, потушите 5 минут и посыпьте зеленью."],
  cuisines="georgian")
R("georgian_bean_soup", "Фасолевый суп по-грузински", "🍲", "lunch dinner", ["stove"], 30, 3,
  [("beans_canned", 300), ("onion", 80), ("carrot", 70), ("garlic", 5), ("greens", 20), ("veg_oil", 10), ("water", 600), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте лук, морковь и чеснок 5 минут.", "Добавьте фасоль и воду, варите 15 минут.", "Разомните часть фасоли, посолите, поперчите и посыпьте зеленью."],
  cuisines="georgian")
R("georgian_chicken_tomato", "Цыплёнок с томатами и чесноком", "🍗", "lunch dinner", ["stove"], 30, 2,
  [("chicken_thigh", 350), ("tomato", 200), ("onion", 80), ("garlic", 10), ("greens", 15), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте курицу до румяной корочки.", "Добавьте лук, томаты и чеснок, тушите под крышкой 15 минут.", "Посолите, поперчите и посыпьте зеленью."],
  cuisines="georgian")
R("georgian_eggplant_tomato_stew", "Рагу из баклажанов и томатов", "🍆", "lunch dinner", ["stove"], 25, 2,
  [("eggplant", 250), ("tomato", 200), ("onion", 80), ("bell_pepper", 100), ("garlic", 5), ("greens", 15), ("veg_oil", 10), ("salt", 1)],
  ["Нарежьте овощи крупными кубиками.", "Обжарьте лук и баклажаны 5 минут, добавьте перец и томаты.", "Тушите 12 минут под крышкой, добавьте чеснок и зелень."],
  cuisines="georgian")
R("georgian_chicken_tabaka", "Цыплёнок табака с чесноком", "🍗", "dinner lunch", ["stove", "oven"], 35, 2,
  [("chicken_thigh", 500), ("garlic", 10), ("greens", 10), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Натрите курицу чесноком, солью и перцем.", "Обжарьте под прессом на сковороде по 10 минут с каждой стороны.", "Доведите до готовности в духовке 10 минут при 190 °C."],
  cuisines="georgian")
R("georgian_zucchini_walnut", "Кабачки с орехами и зеленью", "🥒", "lunch dinner snack", [], 12, 2,
  [("zucchini", 300), ("walnuts", 50), ("garlic", 5), ("greens", 15), ("yogurt", 40), ("salt", 1)],
  ["Нарежьте кабачки тонкими кружочками.", "Разомните орехи с чесноком, зеленью и йогуртом.", "Разложите начинку на кабачки и подавайте."],
  tags="quick light", cuisines="georgian")
R("georgian_pork_tomato", "Свинина с томатами и луком", "🍖", "lunch dinner", ["stove"], 30, 2,
  [("pork_neck", 300), ("tomato", 200), ("onion", 100), ("garlic", 5), ("greens", 15), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Нарежьте свинину кусочками и обжарьте до румяности.", "Добавьте лук и томаты, тушите 15 минут.", "Посолите, поперчите, добавьте чеснок и зелень."],
  cuisines="georgian")

# ============================ MIDDLE EAST (new) =============================
R("me_hummus_breakfast", "Хумус с лепёшкой и яйцом", "🥙", "breakfast lunch", ["stove"], 40, 2,
  [("chickpeas", 120), ("sesame", 30), ("garlic", 5), ("veg_oil", 15), ("lavash", 100), ("eggs", 2), ("salt", 1)],
  ["Замочите нут заранее и варите 30 минут до мягкости.", "Пробейте нут с кунжутом, чесноком, маслом и солью в пасту.", "Подавайте хумус с лавашом и яйцами."],
  tags="mealPrep", cuisines="middle_east")
R("me_shakshuka_feta", "Шакшука с фетой", "🍳", "breakfast", ["stove"], 20, 2,
  [("eggs", 4), ("canned_tomatoes", 250), ("onion", 70), ("bell_pepper", 100), ("feta", 60), ("garlic", 5), ("veg_oil", 10), ("greens", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте лук с перцем и чесноком 5 минут.", "Добавьте томаты, потушите 5 минут и сделайте углубления для яиц.", "Разбейте яйца, посыпьте фетой и готовьте под крышкой 6 минут."],
  cuisines="middle_east")
R("me_lavash_feta_egg", "Лаваш с фетой и яйцом", "🫓", "breakfast snack", ["stove"], 10, 2,
  [("lavash", 120), ("feta", 80), ("eggs", 2), ("tomato", 100), ("greens", 10), ("butter", 5)],
  ["Разомните фету с зеленью, нарежьте томат.", "Обжарьте яйца на масле 3 минуты.", "Заверните яйца, фету и томат в лаваш и подрумяньте на сухой сковороде."],
  cuisines="middle_east")
R("me_yogurt_cucumber_oats", "Овсянка с йогуртом и огурцом", "🥣", "breakfast", [], 8, 1,
  [("oatmeal", 50), ("yogurt", 150), ("cucumber", 100), ("greens", 10), ("veg_oil", 5), ("salt", 1)],
  ["Залейте овсянку йогуртом на 5 минут.", "Добавьте нарезанный огурец и зелень.", "Посолите и сбрызните маслом."],
  tags="quick", cuisines="middle_east homemade")
R("me_hummus_veg", "Хумус с овощами", "🥕", "snack", ["stove"], 40, 2,
  [("chickpeas", 120), ("sesame", 30), ("garlic", 5), ("veg_oil", 15), ("cucumber", 150), ("carrot", 100), ("salt", 1)],
  ["Отварите заранее замоченный нут 30 минут.", "Пробейте нут с кунжутом, чесноком, маслом и солью.", "Подавайте с палочками огурца и моркови."],
  tags="mealPrep light", cuisines="middle_east")
R("me_bulgur_tomato_salad", "Салат из булгура с томатами и зеленью", "🥗", "snack lunch", [], 20, 2,
  [("bulgur", 80), ("tomato", 200), ("cucumber", 120), ("onion", 40), ("greens", 15), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Залейте булгур кипятком на 15 минут.", "Нарежьте овощи и зелень.", "Смешайте, заправьте маслом, солью и перцем."],
  tags="light", cuisines="middle_east mediterranean")
R("me_lavash_roll_feta", "Ролл с фетой, огурцом и зеленью", "🌯", "snack", [], 7, 2,
  [("lavash", 100), ("feta", 80), ("cucumber", 100), ("greens", 10), ("yogurt", 30)],
  ["Разомните фету с йогуртом и зеленью.", "Нарежьте огурец соломкой.", "Выложите на лаваш и сверните рулетом."],
  tags="quick", cuisines="middle_east")
R("me_carrot_sesame_dip", "Морковный дип с кунжутом", "🥕", "snack", [], 12, 2,
  [("carrot", 200), ("yogurt", 100), ("sesame", 15), ("garlic", 3), ("veg_oil", 5), ("salt", 1)],
  ["Натрите морковь на мелкой тёрке.", "Смешайте с йогуртом, кунжутом, чесноком и маслом.", "Посолите и подавайте с лавашом."],
  tags="quick light", cuisines="middle_east")
R("me_chicken_bulgur", "Курица с булгуром и томатами", "🍗", "lunch dinner", ["stove"], 30, 2,
  [("chicken_fillet", 300), ("bulgur", 120), ("tomato", 150), ("onion", 70), ("garlic", 5), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте курицу с луком и чесноком.", "Добавьте булгур, томаты и воду, готовьте 15 минут.", "Посолите, поперчите и дайте настояться 5 минут."],
  cuisines="middle_east")
R("me_falafel_lavash", "Фалафель из нута на лаваше", "🧆", "lunch dinner", ["stove"], 40, 2,
  [("chickpeas", 150), ("onion", 60), ("garlic", 5), ("greens", 15), ("flour", 30), ("sesame", 10), ("veg_oil", 20), ("lavash", 100), ("tomato", 100), ("cucumber", 100), ("salt", 1)],
  ["Замочите нут заранее и пробейте с луком, чесноком, зеленью и мукой.", "Сформируйте шарики и обжарьте в масле до румяности.", "Заверните фалафель с овощами в лаваш."],
  tags="mealPrep", cuisines="middle_east")
R("me_beef_bulgur", "Говядина с булгуром и овощами", "🥘", "lunch dinner", ["stove"], 30, 2,
  [("beef_pulp", 250), ("bulgur", 120), ("tomato", 150), ("bell_pepper", 100), ("onion", 70), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте говядину кусочками до румяности.", "Добавьте овощи и булгур, залейте водой и тушите 20 минут.", "Посолите и поперчите."],
  cuisines="middle_east")
R("me_eggplant_chickpeas", "Баклажаны с нутом и томатами", "🍆", "lunch dinner", ["stove"], 40, 2,
  [("eggplant", 300), ("chickpeas", 120), ("canned_tomatoes", 200), ("onion", 70), ("garlic", 5), ("veg_oil", 10), ("salt", 1)],
  ["Отварите заранее замоченный нут 30 минут.", "Обжарьте баклажаны с луком и чесноком.", "Добавьте нут и томаты, тушите 10 минут."],
  tags="mealPrep", cuisines="middle_east mediterranean")
R("me_chicken_shawarma_bowl", "Шаурма-боул с курицей и булгуром", "🥙", "lunch dinner", ["stove"], 25, 2,
  [("chicken_fillet", 300), ("bulgur", 120), ("cucumber", 100), ("tomato", 100), ("yogurt", 80), ("garlic", 3), ("veg_oil", 10), ("salt", 1)],
  ["Обжарьте курицу с солью до готовности.", "Отварите булгур, нарежьте овощи.", "Смешайте йогурт с чесноком и соберите боул с курицей и овощами."],
  cuisines="middle_east")
R("me_zucchini_yogurt", "Кабачки с йогуртом и кунжутом", "🥒", "lunch dinner snack", ["stove"], 20, 2,
  [("zucchini", 300), ("yogurt", 100), ("sesame", 10), ("garlic", 3), ("veg_oil", 10), ("salt", 1), ("greens", 5)],
  ["Обжарьте кабачки кружочками до румяности.", "Смешайте йогурт с чесноком, солью и зеленью.", "Полейте кабачки соусом и посыпьте кунжутом."],
  tags="light", cuisines="middle_east")

# =============================== MEXICAN (new) ==============================
R("mex_breakfast_burrito", "Завтрак-буррито с яйцом и фасолью", "🌯", "breakfast snack", ["stove"], 15, 2,
  [("tortilla", 100), ("eggs", 3), ("beans_canned", 120), ("corn_canned", 60), ("cheese", 50), ("tomato", 80), ("veg_oil", 8)],
  ["Обжарьте фасоль с кукурузой и томатами 3 минуты.", "Взбейте яйца и приготовьте скрэмбл.", "Заверните начинку с сыром в тортилью и подрумяньте."],
  tags="quick", cuisines="mexican")
R("mex_huevos_rancheros", "Яичница по-мексикански с фасолью", "🍳", "breakfast", ["stove"], 15, 2,
  [("eggs", 4), ("beans_canned", 150), ("canned_tomatoes", 150), ("onion", 50), ("tortilla", 60), ("veg_oil", 10)],
  ["Прогрейте фасоль с томатами и луком.", "Подсушите тортильи на сухой сковороде.", "Пожарьте яйца и подавайте на тортильях с фасолью."],
  tags="quick", extra_dislikes="spicy", cuisines="mexican")
R("mex_avocado_egg_toast", "Тост с авокадо, яйцом и фасолью", "🥑", "breakfast", ["toaster", "stove"], 12, 2,
  [("bread_sliced", 140), ("avocado", 1), ("eggs", 2), ("beans_canned", 100), ("tomato", 80), ("greens", 5)],
  ["Подсушите хлеб в тостере.", "Разомните авокадо с солью и намажьте на тосты.", "Добавьте фасоль, томаты и яйца, посыпьте зеленью."],
  cuisines="mexican homemade")
R("mex_guacamole_tortilla", "Гуакамоле с тортильей", "🥑", "snack", [], 8, 2,
  [("avocado", 1.5), ("tomato", 120), ("onion", 40), ("tortilla", 100), ("greens", 5), ("salt", 1), ("veg_oil", 5)],
  ["Разомните авокадо вилкой.", "Добавьте мелко нарезанные томаты, лук, соль и зелень.", "Подавайте с кусочками тортильи."],
  tags="quick", extra_dislikes="spicy", cuisines="mexican")
R("mex_bean_dip", "Фасолевый дип с тортильей", "🫘", "snack", ["stove"], 12, 2,
  [("beans_canned", 200), ("tomato", 100), ("onion", 30), ("garlic", 3), ("veg_oil", 8), ("tortilla", 80), ("salt", 1)],
  ["Прогрейте фасоль с томатами, луком и чесноком 5 минут.", "Разомните в пасту блендером или вилкой.", "Подавайте с поджаренной тортильей."],
  tags="quick", cuisines="mexican homemade")
R("mex_corn_salad", "Салат с кукурузой, фасолью и томатами", "🌽", "snack lunch", [], 10, 2,
  [("corn_canned", 150), ("beans_canned", 150), ("tomato", 120), ("cucumber", 80), ("onion", 30), ("veg_oil", 10), ("greens", 5), ("salt", 1)],
  ["Слейте жидкость с кукурузы и фасоли.", "Нарежьте томаты, огурец и лук.", "Смешайте, заправьте маслом, солью и зеленью."],
  tags="quick light", cuisines="mexican homemade")
R("mex_tortilla_cheese_roll", "Ролл из тортильи с сыром и кукурузой", "🌯", "snack", [], 6, 2,
  [("tortilla", 100), ("cheese", 80), ("corn_canned", 60), ("yogurt", 30), ("greens", 5)],
  ["Натрите сыр и смешайте с кукурузой и зеленью.", "Смажьте тортилью йогуртом, выложите начинку и сверните.", "Разрежьте на половинки."],
  tags="quick", cuisines="mexican")
R("mex_bean_tacos", "Тако с фасолью и овощами", "🌮", "lunch dinner", ["stove"], 15, 2,
  [("tortilla", 120), ("beans_canned", 200), ("corn_canned", 80), ("tomato", 100), ("cucumber", 60), ("cheese", 50), ("veg_oil", 8)],
  ["Прогрейте фасоль с кукурузой и специями 5 минут.", "Нарежьте овощи, натрите сыр.", "Наполните тортильи начинкой и сложите пополам."],
  tags="quick", extra_dislikes="spicy", cuisines="mexican")
R("mex_chicken_burrito", "Буррито с курицей и рисом", "🌯", "lunch dinner", ["stove"], 25, 2,
  [("tortilla", 120), ("chicken_fillet", 250), ("rice", 120), ("beans_canned", 100), ("tomato", 100), ("cheese", 50), ("onion", 50), ("veg_oil", 10)],
  ["Отварите рис и обжарьте курицу с луком.", "Прогрейте фасоль с томатами.", "Заверните рис, курицу, фасоль и сыр в тортилью."],
  extra_dislikes="spicy", cuisines="mexican")
R("mex_beef_chili", "Чили кон карне с фасолью", "🌶", "lunch dinner", ["stove"], 35, 3,
  [("beef_pulp", 300), ("beans_canned", 250), ("canned_tomatoes", 250), ("onion", 80), ("bell_pepper", 100), ("garlic", 5), ("veg_oil", 10), ("salt", 1)],
  ["Обжарьте говядину с луком, перцем и чесноком.", "Добавьте томаты и фасоль, тушите 20 минут.", "Посолите и дайте настояться 5 минут."],
  tags="mealPrep", extra_dislikes="spicy", cuisines="mexican")
R("mex_quesadilla_chicken", "Кесадилья с курицей и сыром", "🫓", "lunch dinner", ["stove"], 20, 2,
  [("tortilla", 120), ("chicken_fillet", 250), ("cheese", 100), ("tomato", 100), ("onion", 50), ("bell_pepper", 80), ("veg_oil", 8)],
  ["Обжарьте курицу с луком и перцем.", "Положите на половину тортильи курицу, томаты и сыр, накройте второй половиной.", "Обжарьте с двух сторон до расплавления сыра."],
  cuisines="mexican")
R("mex_bean_rice_bowl", "Боул с рисом, фасолью и кукурузой", "🥗", "lunch dinner", ["stove"], 20, 2,
  [("rice", 140), ("beans_canned", 200), ("corn_canned", 100), ("tomato", 100), ("avocado", 0.5), ("greens", 5), ("veg_oil", 8), ("salt", 1)],
  ["Отварите рис.", "Прогрейте фасоль с кукурузой.", "Соберите боул с рисом, фасолью, томатами и авокадо, полейте маслом."],
  cuisines="mexican homemade")
R("mex_fish_tacos", "Тако с треской и капустой", "🐟", "lunch dinner", ["stove"], 20, 2,
  [("tortilla", 120), ("cod", 250), ("cabbage", 150), ("yogurt", 60), ("tomato", 80), ("veg_oil", 8)],
  ["Обжарьте треску кусочками до готовности.", "Нашинкуйте капусту и нарежьте томаты.", "Смешайте йогурт с капустой и подавайте с рыбой в тортильях."],
  extra_dislikes="spicy", cuisines="mexican")

# ====================== RUSSIAN / HOMEMADE (new, 1.6) =======================
R("ru_cottage_berry_olady", "Оладьи творожные с ягодами", "🥞", "breakfast snack", ["stove"], 20, 2,
  [("cottage_cheese", 200), ("eggs", 2), ("flour", 60), ("sugar", 15), ("veg_oil", 10), ("frozen_berries", 100), ("yogurt", 60)],
  ["Разомните творог с яйцами, сахаром и мукой.", "Обжарьте оладьи по 3 минуты с каждой стороны.", "Подавайте с йогуртом и размороженными ягодами."],
  tags="kidFriendly", cuisines="russian homemade")
R("ru_potato_mushrooms_oven", "Картофель с грибами в духовке", "🥔", "lunch dinner", ["oven"], 35, 2,
  [("potato", 400), ("mushrooms", 200), ("onion", 80), ("cheese", 60), ("sour_cream", 60), ("veg_oil", 10), ("salt", 1), ("greens", 5)],
  ["Нарежьте картофель и грибы, смешайте с луком и маслом.", "Выложите в форму и запекайте 25 минут при 190 °C.", "Посыпьте сыром, верните в духовку на 5 минут, подавайте со сметаной и зеленью."],
  cuisines="russian homemade")
R("ru_lazy_cabbage_pies", "Ленивые пирожки с капустой", "🥟", "snack lunch", ["stove"], 25, 2,
  [("lavash", 120), ("cabbage", 200), ("eggs", 1), ("onion", 50), ("carrot", 50), ("veg_oil", 10), ("salt", 1)],
  ["Потушите капусту с луком и морковью 10 минут.", "Смешайте с варёным яйцом, заверните в лаваш.", "Обжарьте пирожки на сухой сковороде по 2 минуты с каждой стороны."],
  cuisines="russian homemade")
R("ru_beet_salad_cheese", "Салат из свёклы с сыром и чесноком", "🥗", "snack lunch", [], 10, 2,
  [("beetroot", 200), ("cheese", 60), ("garlic", 5), ("mayonnaise", 20), ("walnuts", 20)],
  ["Отварите или запеките свёклу и натрите на тёрке.", "Добавьте тёртый сыр, чеснок и орехи.", "Заправьте майонезом и перемешайте."],
  tags="quick", cuisines="russian")
R("ru_cottage_casserole_berries", "Творожная запеканка с ягодами", "🍮", "breakfast", ["oven"], 30, 2,
  [("cottage_cheese", 300), ("eggs", 2), ("sugar", 20), ("flour", 30), ("frozen_berries", 100), ("sour_cream", 40)],
  ["Разомните творог с яйцами, сахаром и мукой.", "Добавьте ягоды и выложите в форму.", "Запекайте 25 минут при 180 °C, подавайте со сметаной."],
  tags="kidFriendly", cuisines="russian homemade")
R("ru_fish_pie_lavash", "Пирог с рыбой на лаваше", "🐟", "lunch dinner", ["oven"], 25, 2,
  [("lavash", 150), ("canned_tuna", 185), ("rice", 80), ("onion", 60), ("eggs", 1), ("cheese", 40), ("mayonnaise", 20)],
  ["Отварите рис и смешайте с тунцом, луком, яйцом и майонезом.", "Выложите начинку на лаваш и посыпьте сыром.", "Запекайте 15 минут при 190 °C."],
  cuisines="russian homemade")
R("ru_zucchini_potato_pancakes", "Оладьи из кабачков с картофелем", "🥔", "lunch dinner snack", ["stove"], 25, 2,
  [("zucchini", 200), ("potato", 150), ("eggs", 2), ("flour", 50), ("sour_cream", 60), ("veg_oil", 10), ("salt", 1), ("greens", 5)],
  ["Натрите кабачки и картофель на тёрке, слегка отожмите.", "Смешайте с яйцами, мукой и солью.", "Обжарьте оладьи на масле по 3 минуты с каждой стороны, подавайте со сметаной."],
  cuisines="russian homemade")
R("home_oatmeal_cottage_apple", "Овсянка с творогом и яблоком", "🍏", "breakfast", ["stove"], 10, 1,
  [("oatmeal", 50), ("milk", 150), ("cottage_cheese", 100), ("apple", 100), ("honey", 8)],
  ["Сварите овсянку на молоке 5–6 минут.", "Добавьте творог и нарезанное яблоко.", "Прогрейте минуту и полейте мёдом."],
  tags="kidFriendly", cuisines="homemade")
R("home_lentil_veg_soup", "Суп из чечевицы с овощами", "🍲", "lunch dinner", ["stove"], 30, 2,
  [("lentils", 120), ("potato", 150), ("carrot", 80), ("onion", 70), ("tomato_paste", 20), ("veg_oil", 10), ("water", 700), ("salt", 1), ("greens", 5)],
  ["Обжарьте лук с морковью и томатной пастой 5 минут.", "Добавьте картофель, чечевицу и воду, варите 20 минут.", "Посолите и посыпьте зеленью."],
  tags="mealPrep", cuisines="homemade mediterranean")
R("home_chicken_fajita_lavash", "Фахита с курицей в лаваше", "🌯", "lunch dinner", ["stove"], 20, 2,
  [("chicken_fillet", 250), ("bell_pepper", 150), ("onion", 70), ("lavash", 100), ("veg_oil", 10), ("salt", 1), ("black_pepper", 0.5)],
  ["Обжарьте курицу с перцем и луком 10 минут, посолите и поперчите.", "Прогрейте лаваш на сухой сковороде.", "Заверните начинку в лаваш и разрежьте пополам."],
  cuisines="homemade mexican")
R("home_cottage_berry_smoothie", "Смузи с творогом и ягодами", "🥤", "breakfast snack", ["blender"], 5, 1,
  [("cottage_cheese", 100), ("frozen_berries", 100), ("banana", 80), ("milk", 150), ("honey", 8)],
  ["Положите все ингредиенты в чашу блендера.", "Взбейте до однородности 30–40 секунд.", "Перелейте в стакан и подавайте."],
  tags="quick", cuisines="homemade")

# ----------------------------- BUILD & VALIDATE -----------------------------
def build():
    errors = []

    # --- recipe nutrition, diets, pricing
    out_recipes = []
    used_ings = set()
    for r in RECIPES:
        rid = r["id"]
        cuisines = r["cuisines"] or [c for c in LEGACY_CUISINES.get(rid, "").split() if c]
        if not cuisines:
            errors.append(f"{rid}: no cuisine tags")
        for c in cuisines:
            if c not in ALLOWED_CUISINES:
                errors.append(f"{rid}: bad cuisine {c}")
        for m in r["meals"]:
            if m not in ALLOWED_MEALS:
                errors.append(f"{rid}: bad meal {m}")
        for a in r["appliances"]:
            if a not in ALLOWED_APPLIANCES:
                errors.append(f"{rid}: bad appliance {a}")
        if not r["steps"]:
            errors.append(f"{rid}: no steps")
        # nutrition
        kcal = prot = fat = carb = 0.0
        price_sum = 0.0
        ings_tags = set()
        names_main = []
        for iid, amount in r["items"]:
            if iid not in ING_BY_ID:
                errors.append(f"{rid}: unknown ingredient {iid}")
                continue
            ing = ING_BY_ID[iid]
            used_ings.add(iid)
            ings_tags.update(ing["tags"])
            if ing["unit"] == "g" or ing["unit"] == "ml":
                grams = float(amount)
            else:
                grams = float(amount) * ing["pieceG"]
            k, p, f, c = ing["kbju"]
            kcal += grams * k / 100.0
            prot += grams * p / 100.0
            fat += grams * f / 100.0
            carb += grams * c / 100.0
            if not ing["staple"]:
                # Indicative cost of the products used in the recipe (proportional share of a pack),
                # not the price of whole packs — packs are rounded and shared in the weekly cart.
                price_sum += amount / ing["packSize"] * ing["price"]
            if not ing["staple"] and len(names_main) < 3:
                names_main.append(ing["name"][0].lower() + ing["name"][1:])
        s = r["servings"]
        kbju = dict(kcal=round(kcal / s), protein=round(prot / s, 1), fat=round(fat / s, 1), carbs=round(carb / s, 1))
        vegetarian = not (ings_tags & {"meat", "fish", "seafood"})
        vegan = not (ings_tags & ANIMAL)
        lean = not (ings_tags & ANIMAL)
        high_protein = kbju["protein"] >= 18.0
        keto = kbju["carbs"] <= 8.0
        diet = ["homemade"]
        if vegetarian:
            diet.append("vegetarian")
        if vegan:
            diet.append("vegan")
        if lean:
            diet.append("lean")
        if high_protein:
            diet.append("highProtein")
        if keto:
            diet.append("keto")
        if r["mediterranean"] or "mediterranean" in cuisines:
            diet.append("mediterranean")
        allergens = sorted(ings_tags & set(ALLERGENS))
        dislikes = sorted((ings_tags & set(DISLIKES)) | set(r["extra_dislikes"]))
        tags = set(r["tags"])
        if r["time"] <= 20:
            tags.add("quick")
        if any(ING_BY_ID[i]["homemade"] for i, _ in r["items"] if i in ING_BY_ID):
            tags.add("usesHomemade")
        desc = "В основе — " + ", ".join(names_main) + "."
        out = dict(
            id=rid, title=r["title"], emoji=r["emoji"], mealTypes=r["meals"],
            appliances=r["appliances"], diet=diet, allergens=allergens, dislikes=dislikes,
            timeMin=r["time"], servings=s, tags=sorted(tags),
            ingredients=[dict(ingredientId=i, amount=a) for i, a in r["items"]],
            steps=r["steps"], kbju=kbju,
            costPerServing=round(price_sum / s), description=desc,
            cuisines=cuisines,
        )
        out_recipes.append(out)

    ids = [r["id"] for r in out_recipes]
    if len(ids) != len(set(ids)):
        errors.append("duplicate recipe ids")
    titles = [r["title"] for r in out_recipes]
    if len(titles) != len(set(titles)):
        errors.append("duplicate recipe titles")
    for cuisine in ALLOWED_CUISINES:
        in_cuisine = [r for r in out_recipes if cuisine in r["cuisines"]]
        for m in ("breakfast", "lunch", "dinner", "snack"):
            cnt = sum(1 for r in in_cuisine if m in r["mealTypes"])
            if cnt < 2:
                errors.append(f"cuisine {cuisine}: needs >=2 {m} recipes, has {cnt}")
    for ing in ING:
        if ing["id"] not in used_ings:
            errors.append(f"ingredient not used in any recipe: {ing['id']}")
        if ing["department"] not in DEPT_IDS:
            errors.append(f"{ing['id']}: bad department")
        if ing["unit"] not in ("g", "ml", "pcs"):
            errors.append(f"{ing['id']}: bad unit")
        if ing["homemade"] and not ing["stockStep"]:
            errors.append(f"{ing['id']}: homemade without stockStep")
    for r in out_recipes:
        seen = set()
        for it in r["ingredients"]:
            if it["ingredientId"] in seen:
                errors.append(f"{r['id']}: duplicate ingredient {it['ingredientId']}")
            seen.add(it["ingredientId"])

    # --- outputs
    departments = [dict(id=d, title=t, emoji=e) for d, t, e in DEPARTMENTS]
    ingredients = []
    products = []
    for n, ing in enumerate(ING):
        ingredients.append(dict(
            id=ing["id"], name=ing["name"], emoji=ing["emoji"], unit=ing["unit"],
            department=ing["department"], tags=ing["tags"], homemade=ing["homemade"],
            stockStep=ing["stockStep"], stockLabel=ing["stockLabel"], staple=ing["staple"],
        ))
        old = ing["oldPrice"]
        discount = 0
        if old and old > ing["price"]:
            discount = round((1 - ing["price"] / old) * 100)
        products.append(dict(
            ingredientId=ing["id"], title=ing["name"], packSize=ing["packSize"],
            packLabel=ing["packLabel"], unit=ing["unit"], price=ing["price"],
            oldPrice=old, discountPercent=discount,
        ))
    # put recipe cards in a stable, pleasant order: grouped by meal type
    meal_order = {"breakfast": 0, "lunch": 1, "dinner": 2, "snack": 3}
    out_recipes.sort(key=lambda r: (meal_order[r["mealTypes"][0]], r["title"]))

    return dict(departments=departments, ingredients=ingredients, products=products, recipes=out_recipes), errors


def main():
    data, errors = build()
    if errors:
        print("VALIDATION ERRORS:")
        for e in errors:
            print(" -", e)
        raise SystemExit(1)
    OUT.mkdir(parents=True, exist_ok=True)
    for name, obj in data.items():
        (OUT / f"{name}.json").write_text(json.dumps(obj, ensure_ascii=False, indent=1), encoding="utf-8")

    recipes = data["recipes"]
    print("OK: wrote catalog to", OUT)
    print(f"departments={len(data['departments'])} ingredients={len(data['ingredients'])} "
          f"products={len(data['products'])} recipes={len(recipes)}")
    promos = [p for p in data["products"] if p["oldPrice"]]
    print(f"promo products: {len(promos)}")
    for m in ("breakfast", "lunch", "dinner", "snack"):
        print(f"  {m}: {sum(1 for r in recipes if m in r['mealTypes'])}")
    for d in ("vegetarian", "vegan", "keto", "highProtein", "lean", "mediterranean", "homemade"):
        print(f"  diet {d}: {sum(1 for r in recipes if d in r['diet'])}")
    for a in sorted(ALLOWED_APPLIANCES):
        print(f"  appliance {a}: {sum(1 for r in recipes if a in r['appliances'])}")
    no_cook = [r for r in recipes if not r["appliances"]]
    print(f"  no-cook: {len(no_cook)}")
    for m in ("breakfast", "lunch", "dinner", "snack"):
        print(f"    no-cook {m}: {sum(1 for r in no_cook if m in r['mealTypes'])}")
    print(f"  mealPrep: {sum(1 for r in recipes if 'mealPrep' in r['tags'])}")
    print(f"  usesHomemade: {sum(1 for r in recipes if 'usesHomemade' in r['tags'])}")
    print(f"  homemade ingredients: {sum(1 for i in data['ingredients'] if i['homemade'])}")
    costs = sorted(r["costPerServing"] for r in recipes)
    print(f"  cost/serving min={costs[0]} median={costs[len(costs)//2]} max={costs[-1]}")
    for c in ALLOWED_CUISINES:
        rs = [r for r in recipes if c in r["cuisines"]]
        print(f"  cuisine {c}: {len(rs)} recipes; " + ", ".join(
            f"{m}={sum(1 for r in rs if m in r['mealTypes'])}" for m in ("breakfast", "lunch", "dinner", "snack")
        ))
    allergens_found = set()
    for r in recipes:
        allergens_found.update(r["allergens"])
    print("  allergens covered:", sorted(allergens_found))
    dislikes_found = set()
    for r in recipes:
        dislikes_found.update(r["dislikes"])
    print("  dislikes without recipes:", sorted(set(DISLIKES) - dislikes_found))


if __name__ == "__main__":
    main()
