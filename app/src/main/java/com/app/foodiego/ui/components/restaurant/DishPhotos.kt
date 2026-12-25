package com.app.foodiego.ui.components.restaurant

import com.app.foodiego.R
import com.app.foodiego.domain.DishGroup

/** Photos from Wikimedia Commons, cropped to 3:2. Full credits: docs/asset-licenses/dish-photos.json */
internal val dishPhotos: Map<DishGroup, List<DishPhoto>> = mapOf(
    DishGroup.MiQuang to listOf(
        DishPhoto(R.drawable.dish_mi_quang_1, "Alpha", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:Mi_Quang_-_Quan_Hat_Mi_Quang,_Cao_Lau_VND2000.jpg"),
        DishPhoto(R.drawable.dish_mi_quang_2, "Jpatokal", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Mi_Quang_1A_Danang.jpg"),
        DishPhoto(R.drawable.dish_mi_quang_3, "Chainwit", "CC BY 4.0", "https://commons.wikimedia.org/wiki/File:Mi_Quang_Hoi_An_(2024).jpg"),
        DishPhoto(R.drawable.dish_mi_quang_4, "Christopher Crouzet", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:M%C3%AC_Qu%E1%BA%A3ng,_Da_Nang,_Vietnam.jpg"),
    ),
    DishGroup.CaoLau to listOf(
        DishPhoto(R.drawable.dish_cao_lau_1, "Christophe95", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Cao_l%E1%BA%A7u_in_Hoi_An.jpg"),
    ),
    DishGroup.BunBo to listOf(
        DishPhoto(R.drawable.dish_bun_bo_1, "Alpha from Melbourne, Australia", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:B%C3%BAn_b%C3%B2_hu%C3%AA_close-up_-_Dakao_Hoang.jpg"),
        DishPhoto(R.drawable.dish_bun_bo_2, "Kham Tran", "CC BY 3.0", "https://commons.wikimedia.org/wiki/File:Bun-Bo-Hue-from-Huong-Giang-2011.jpg"),
        DishPhoto(R.drawable.dish_bun_bo_3, "Vinnie Cartabiano", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:B%C3%BAn_b%C3%B2_Hu%E1%BA%BF_(39838132032).jpg"),
    ),
    DishGroup.BunCa to listOf(
        DishPhoto(R.drawable.dish_bun_ca_1, "Phương Huy", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:B%C3%BAn_c%C3%A1_Ki%C3%AAn_Giang,_qu%C3%A1n_C%C3%B4_Ba,_20201123.jpg"),
        DishPhoto(R.drawable.dish_bun_ca_2, "Phương Huy", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:B%C3%BAn_c%C3%A1_r%C3%B4,_ng14th8n2022_(1).jpg"),
        DishPhoto(R.drawable.dish_bun_ca_3, "Viethavvh", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:B%C3%BAn_c%C3%A1.JPG"),
    ),
    DishGroup.BanhCanh to listOf(
        DishPhoto(R.drawable.dish_banh_canh_1, "Phương Huy", "Public domain", "https://commons.wikimedia.org/wiki/File:B%C3%A1nh_canh_v%E1%BB%8Bt_(ch%C3%A1o_v%E1%BB%8Bt)_Ph%C6%B0%E1%BB%9Dng_3-%C4%90%C3%B4ng_H%C3%A0_(Chu%E1%BB%93n_con_m%E1%BB%A5_Qu%E1%BB%B5)_(2).jpg"),
    ),
    DishGroup.BunRieu to listOf(
        DishPhoto(R.drawable.dish_bun_rieu_1, "Alpha from Melbourne, Australia", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:Bun_Rieu_-_Dakao_Hoang.jpg"),
    ),
    DishGroup.BanhXeo to listOf(
        DishPhoto(R.drawable.dish_banh_xeo_1, "freshcrackedpepper", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:Banh_Xeo,_Eden_Center.jpg"),
        DishPhoto(R.drawable.dish_banh_xeo_2, "Ser Amantio di Nicolao", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:B%C3%A1nh_x%C3%A8o_with_pork_sausage_and_shrimp_served_with_various_garnishes.jpg"),
    ),
    DishGroup.BanhMi to listOf(
        DishPhoto(R.drawable.dish_banh_mi_1, "The Hippie Triathlete from Encinitas, United States", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:Banh_mi_at_Eden_Center_(4381046538).jpg"),
        DishPhoto(R.drawable.dish_banh_mi_2, "Phương Huy", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:B%C3%A1nh_m%C3%AC_ch%E1%BA%A3_c%C3%A1_%C3%81nh_H%E1%BB%93ng_qu%E1%BA%ADn_3,_ng%C3%A0y_24_th%C3%A1ng_12_n%C4%83m_2018_(2).jpg"),
    ),
    DishGroup.BanhBeo to listOf(
        DishPhoto(R.drawable.dish_banh_beo_1, "Nha Nghi La from Ho Chi Minh, Viet Nam", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:B%C3%A1nh_b%C3%A8o_ch%C3%A9n.jpg"),
    ),
    DishGroup.Pho to listOf(
        DishPhoto(R.drawable.dish_pho_1, "avlxyz", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:Beef_pho_2.jpg"),
        DishPhoto(R.drawable.dish_pho_2, "Mawenag Lauengia 2336", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:HK_SSP_%E6%B7%B1%E6%B0%B4%E5%9F%97_Sham_Shui_Po_%E5%85%83%E5%B7%9E%E8%A1%97_133_Un_Chau_Street_%E9%BE%8D%E9%B3%B3%E5%A4%A7%E5%BB%88_Lung_Fung_Building_%E8%B6%8A%E5%BC%8F%E8%B6%8A%E5%A5%BD%E5%91%B3_Pho_Lotus_Vietnamese_Cuisine_Restaurant_food_June_2021_SS2_12.jpg"),
        DishPhoto(R.drawable.dish_pho_3, "Andy Li", "CC0", "https://commons.wikimedia.org/wiki/File:Pho_Bo_by_Banh_%26_Mee_in_Kirkgate_Market.jpg"),
    ),
    DishGroup.Bun to listOf(
        DishPhoto(R.drawable.dish_bun_1, "Calvin Neonardi", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:B%C3%BAn_Th%E1%BB%8Bt_N%C6%B0%E1%BB%9Bng_Ch%E1%BA%A3_Gi%C3%B2.JPG"),
        DishPhoto(R.drawable.dish_bun_2, "N509FZ", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:B%C3%BAn_th%E1%BB%8Bt_n%C6%B0%E1%BB%9Bng_b%C3%B2_in_Xizhimen_(20141226135500).JPG"),
    ),
    DishGroup.HuTieu to listOf(
        DishPhoto(R.drawable.dish_hu_tieu_1, "Tonbi ko", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:H%E1%BB%A7_ti%E1%BA%BFu_h%E1%BA%A3i_s%E1%BA%A3n_kh%C3%B4_h%C3%A0_ti%C3%AAn.jpg"),
    ),
    DishGroup.Com to listOf(
        DishPhoto(R.drawable.dish_com_1, "Phương Huy", "CC0", "https://commons.wikimedia.org/wiki/File:C%C6%A1m_t%E1%BA%A5m_SG_%E1%BB%9F_ch%E1%BB%A3_BL_ng8th4n2023_(d%C4%A9a_c%C6%A1m_s%C6%B0%E1%BB%9Dn_tr%E1%BB%A9ng_ch%E1%BA%A3)_(3).jpg"),
        DishPhoto(R.drawable.dish_com_2, "Kham Tran", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Com-Tam-2008.jpg"),
    ),
    DishGroup.ComGa to listOf(
        DishPhoto(R.drawable.dish_com_ga_1, "Vee Satayamas from Bangkok, Thailand", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:(So-called%3F)_Hainan-style_Chicken_Rice_in_Bangkok_(48881306971).jpg"),
    ),
    DishGroup.Cuon to listOf(
        DishPhoto(R.drawable.dish_cuon_1, "Andy Li", "CC0", "https://commons.wikimedia.org/wiki/File:Prawn_Rice_Paper_Roll_-_Lunch_Deli,_Brighton_2026-09-29.jpg"),
    ),
    DishGroup.Chay to listOf(
        DishPhoto(R.drawable.dish_chay_1, "AilinParsa", "CC0", "https://commons.wikimedia.org/wiki/File:Ailin7VeganTofu.jpg"),
        DishPhoto(R.drawable.dish_chay_2, "FitTasteTic", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:10_minute_Recipe_for_a_Healthy_Garden_Salad_-_49859886512.jpg"),
    ),
    DishGroup.HaiSan to listOf(
        DishPhoto(R.drawable.dish_hai_san_1, "Gatorfan252525", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Blackened_tilapia_with_Cajun_spices,_lemon_and_lime_juice.jpg"),
        DishPhoto(R.drawable.dish_hai_san_2, "PsamatheM", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:06-Kep_Crab_Market_Cambodia-nX-9.jpg"),
        DishPhoto(R.drawable.dish_hai_san_3, "Phương Huy", "Public domain", "https://commons.wikimedia.org/wiki/File:Ngh%C3%AAu_l%E1%BB%A5a_Nha_Trang_(1).jpg"),
    ),
    DishGroup.Lau to listOf(
        DishPhoto(R.drawable.dish_lau_1, "Phương Huy", "Public domain", "https://commons.wikimedia.org/wiki/File:L%E1%BA%A9u_b%C3%B2_t%E1%BA%A1i_qu%C3%A1n_B%C3%B2_c%C6%B0%E1%BB%9Di_(5).jpg"),
    ),
    DishGroup.Han to listOf(
        DishPhoto(R.drawable.dish_han_1, "ProjectManhattan", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Bibimbap_2.jpg"),
        DishPhoto(R.drawable.dish_han_2, "雪倫", "Public domain", "https://commons.wikimedia.org/wiki/File:Bibimbap_seafood.JPG"),
    ),
    DishGroup.Nhat to listOf(
        DishPhoto(R.drawable.dish_nhat_1, "Jiaqian AirplaneFan", "CC BY 3.0", "https://commons.wikimedia.org/wiki/File:Large_plate_of_sushis_-_panoramio.jpg"),
        DishPhoto(R.drawable.dish_nhat_2, "Khaled", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Sushi_boat_(1).jpg"),
    ),
    DishGroup.Ramen to listOf(
        DishPhoto(R.drawable.dish_ramen_1, "0Zephiron0", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Free-photo-of-a-bowl-of-ramen-with-eggs-and-meat.jpg"),
    ),
    DishGroup.AnDo to listOf(
        DishPhoto(R.drawable.dish_an_do_1, "Chandumania", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Full_Meals.jpg"),
        DishPhoto(R.drawable.dish_an_do_2, "Sohini Kumar", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Butter_Nan_and_Chicken_Tikka_Masala.jpg"),
    ),
    DishGroup.Pizza to listOf(
        DishPhoto(R.drawable.dish_pizza_1, "Valerio Capello at English Wikipedia", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Eq_it-na_pizza-margherita_sep2005_sml.jpg"),
        DishPhoto(R.drawable.dish_pizza_2, "pelican", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:Margherita_-_Five50_Aria.jpg"),
    ),
    DishGroup.Pasta to listOf(
        DishPhoto(R.drawable.dish_pasta_1, "Kolforn", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:-2019-01-28_Spaghetti_carbonara,_Cromer.JPG"),
    ),
    DishGroup.Burger to listOf(
        DishPhoto(R.drawable.dish_burger_1, "Horacio Cambeiro", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Homemade_Argentine_hamburger_with_fried_potatoes.jpg"),
        DishPhoto(R.drawable.dish_burger_2, "Personal Creations", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:Breakfast_burger_bacon_sausage_tater_tots_egg_biscuit_cheese_(27801930034).jpg"),
    ),
    DishGroup.GaRan to listOf(
        DishPhoto(R.drawable.dish_ga_ran_1, "Neil Conway from Oakland, USA", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:Addendum_Fried_Chicken_(5975971946).jpg"),
        DishPhoto(R.drawable.dish_ga_ran_2, "StoppedTime", "CC0", "https://commons.wikimedia.org/wiki/File:Chicken_Kaarage.jpg"),
    ),
    DishGroup.Thai to listOf(
        DishPhoto(R.drawable.dish_thai_1, "MingUsuam Kimz", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:HK_TST_%E5%B0%96%E6%B2%99%E5%92%80_Tsim_Sha_Tsui_%E5%BB%A3%E6%9D%B1%E9%81%93_120_Canton_Road_%E6%B5%B7%E5%A8%81%E5%95%86%E6%A5%AD%E4%B8%AD%E5%BF%83_VIP_Commercial_Centre_16th_floor_%E7%9A%87%E5%90%8E%E6%B3%B0%E5%9C%8B%E5%BB%9A%E6%88%BF_Queen%27s_Kitchen_Restaurant_lunch_Thai_food_December_2020_SS2_06.jpg"),
    ),
    DishGroup.DimSum to listOf(
        DishPhoto(R.drawable.dish_dim_sum_1, "LeonardKong", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:Chinese_DimSum_(9023590541).jpg"),
    ),
    DishGroup.Steak to listOf(
        DishPhoto(R.drawable.dish_steak_1, "Apeach316", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:American_rib_eye_beef_steak_lunch.jpg"),
        DishPhoto(R.drawable.dish_steak_2, "JIP", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Beef_steak_at_restaurant_Santa_Clara.jpg"),
    ),
    DishGroup.Taco to listOf(
        DishPhoto(R.drawable.dish_taco_1, "Horacio Cambeiro", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Tacos_caseros_bien_cargados_carne_molida_salteada_con_morr%C3%B3n,_cebolla_y_especias,_coronados_con_tomate_fresco_y_salsa_suave_de_aj%C3%AD.jpg"),
    ),
    DishGroup.Brunch to listOf(
        DishPhoto(R.drawable.dish_brunch_1, "Andrew Currie", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:BQM_Diner_Pancakes_%26_Sausage.jpg"),
    ),
    DishGroup.CaPhe to listOf(
        DishPhoto(R.drawable.dish_ca_phe_1, "Phương Huy", "CC0", "https://commons.wikimedia.org/wiki/File:Cafe_%C4%90%E1%BA%A3o_c%C3%A1_Koi_ng10th9n2022_(ly_c%C3%A0_ph%C3%AA_s%E1%BB%AFa_n%C3%B3ng)_(2).jpg"),
        DishPhoto(R.drawable.dish_ca_phe_2, "Phương Huy", "CC0", "https://commons.wikimedia.org/wiki/File:Cafe_Qu%E1%BB%91c_H%C3%B9ng_ng4th9n2022_(c%C3%A0_ph%C3%AA_phin_%C4%91ang_pha)_(2).jpg"),
        DishPhoto(R.drawable.dish_ca_phe_3, "Phương Huy", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Cafe_29,_T%E1%BA%BFt_2022_(c%C3%A0_ph%C3%AA_Khe_Sanh)_(1).jpg"),
        DishPhoto(R.drawable.dish_ca_phe_4, "Mykim0918", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:%22a_cup_of_cpffee_at_munsan_coffee_cafe_2021_from145.jpg%22.jpg"),
        DishPhoto(R.drawable.dish_ca_phe_5, "Mike Peel", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:At_Vienna_2025_480.jpg"),
        DishPhoto(R.drawable.dish_ca_phe_6, "Alex Chan", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:Cappuccino_in_cafe_shop.jpg"),
        DishPhoto(R.drawable.dish_ca_phe_7, "Timi-Ling", "CC0", "https://commons.wikimedia.org/wiki/File:Cafe_in_Vietnam.jpg"),
    ),
    DishGroup.Tra to listOf(
        DishPhoto(R.drawable.dish_tra_1, "Edna Winti", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:Heat_wave_relief.jpg"),
        DishPhoto(R.drawable.dish_tra_2, "FHSING MAgasdk", "CC0", "https://commons.wikimedia.org/wiki/File:HK_MK_%E6%97%BA%E8%A7%92_Mong_Kok_%E5%A5%B6%E8%B7%AF%E8%87%A3%E8%A1%97_6_Nelson_Street_%E5%BD%8C%E6%95%A6%E9%81%93_636_Nathan_Road_%E6%B0%B8%E9%9A%86%E9%8A%80%E8%A1%8C%E4%B8%AD%E5%BF%83_CMB_Wing_Lung_Bank_Centre_shop_%E8%8A%B1%E5%9C%92%E9%A4%90%E5%BB%B3_Sweetheart_Garden_Restaurant_drink_milk_tea_cup_October_2025_N13P_05.jpg"),
    ),
    DishGroup.Che to listOf(
        DishPhoto(R.drawable.dish_che_1, "Phương Huy", "Public domain", "https://commons.wikimedia.org/wiki/File:Ch%C3%A8_%C4%91%E1%BA%ADu_%C4%91en_nh%C3%A0_l%C3%A0m_(th%C3%A1ng_1_n%C4%83m_2018)_(4).jpg"),
    ),
    DishGroup.Kem to listOf(
        DishPhoto(R.drawable.dish_kem_1, "Rebecrs", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Amorino_Gelato_Flowers_and_Macaroons.jpg"),
        DishPhoto(R.drawable.dish_kem_2, "Olivier Lejade from France", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:Antananarivo_20.JPG_(2532810933).jpg"),
    ),
    DishGroup.TiemBanh to listOf(
        DishPhoto(R.drawable.dish_tiem_banh_1, "Raysonho @ Open Grid Scheduler / Grid Engine", "CC0", "https://commons.wikimedia.org/wiki/File:APileOfCroissants.jpg"),
        DishPhoto(R.drawable.dish_tiem_banh_2, "Ramesh NG", "CC BY-SA 2.0", "https://commons.wikimedia.org/wiki/File:Assorted_Pastries_-_Indian.jpg"),
    ),
    DishGroup.Cocktail to listOf(
        DishPhoto(R.drawable.dish_cocktail_1, "cloud.shepherd", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:After_a_long_day..._(18987453125).jpg"),
        DishPhoto(R.drawable.dish_cocktail_2, "Calpay", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Citrojito_Mojito.jpg"),
        DishPhoto(R.drawable.dish_cocktail_3, "Janine from Mililani, Hawaii, United States", "CC BY 2.0", "https://commons.wikimedia.org/wiki/File:Mango_mojito.jpg"),
    ),
    DishGroup.Bia to listOf(
        DishPhoto(R.drawable.dish_bia_1, "Jon Sullivan", "Public domain", "https://commons.wikimedia.org/wiki/File:Beer_and_bread.jpg"),
        DishPhoto(R.drawable.dish_bia_2, "JIP", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Beers_to_taste_at_Helsinki_Beer_Festival_2016.jpg"),
    ),
    DishGroup.KhuAmThuc to listOf(
        DishPhoto(R.drawable.dish_khu_am_thuc_1, "FrogsLegs71", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Live_seafood_for_sale_in_Phu_Quoc_night_market_Vietnam_4.jpg"),
    ),
    DishGroup.NhaHang to listOf(
        DishPhoto(R.drawable.dish_nha_hang_1, "Phương Huy", "Public domain", "https://commons.wikimedia.org/wiki/File:B%E1%BB%AFa_c%C6%A1m_gia_%C4%91%C3%ACnh,_th%C3%A1ng_4_n%C4%83m_2018_(12).jpg"),
        DishPhoto(R.drawable.dish_nha_hang_2, "Buileducanh", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:Ban_thuc_an.jpg"),
        DishPhoto(R.drawable.dish_nha_hang_3, "Phương Huy", "Public domain", "https://commons.wikimedia.org/wiki/File:B%E1%BB%AFa_c%C6%A1m_gia_%C4%91%C3%ACnh,_th%C3%A1ng_4_n%C4%83m_2018_(6).jpg"),
        DishPhoto(R.drawable.dish_nha_hang_4, "Baoothersks", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:Ba_kh%C3%ADa_mu%E1%BB%91i.jpg"),
        DishPhoto(R.drawable.dish_nha_hang_5, "jetsun", "CC BY-SA 3.0", "https://commons.wikimedia.org/wiki/File:-_panoramio_(3363).jpg"),
        DishPhoto(R.drawable.dish_nha_hang_6, "Christopher Crouzet", "CC BY-SA 4.0", "https://commons.wikimedia.org/wiki/File:C%C6%A1m_Chi%C3%AAn,_Da_Nang,_Vietnam.jpg"),
    ),
)
