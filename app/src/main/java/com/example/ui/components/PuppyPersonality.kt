package com.example.ui.components

import android.content.SharedPreferences
import com.example.data.local.TransactionType
import com.example.util.AssistantLanguage
import com.example.util.FinanceUiText
import java.text.Normalizer
import kotlin.random.Random

/** Small offline joke bank. It avoids recent lines so the companion does not sound repetitive. */
object PuppyPersonality {
    private data class Dialogue(val id: String, val text: String)

    fun reaction(
        prefs: SharedPreferences,
        language: AssistantLanguage,
        categoryName: String?,
        accountName: String?,
        type: String,
        amount: Double,
        balance: Double,
        averageIncome: Double,
        recentCategoryCount: Int
    ): String {
        val category = normalized(categoryName.orEmpty())
        val account = normalized(accountName.orEmpty())
        val group = when {
            type == TransactionType.INCOME && (amount >= maxOf(5000.0, averageIncome * 1.5) || amount >= 10000.0) -> "large_income"
            balance < 500.0 -> "low_balance"
            type == TransactionType.EXPENSE && recentCategoryCount >= 4 -> "habit"
            type == TransactionType.INCOME || type == TransactionType.DEBT_IN -> when {
                listOf("salary", "payroll", "wage", "paie", "salaire", "راتب", "خلاص").any(category::contains) -> "salary"
                else -> "income"
            }
            listOf("saving", "savings", "epargne", "ادخار", "توفير").any(category::contains) -> "savings"
            listOf("bill", "facture", "utility", "loyer", "فاتورة", "الكراء").any(category::contains) -> "bills"
            listOf("transport", "taxi", "bus", "train", "car", "fuel", "transport", "نقل", "طاكسي").any(category::contains) -> "transport"
            listOf("coffee", "cafe", "café", "قهوة").any(category::contains) -> "coffee"
            listOf("food", "restaurant", "grocery", "groceries", "market", "repas", "nourriture", "أكل", "ماكلة").any(category::contains) -> "food"
            listOf("shop", "shopping", "clothing", "achat", "courses", "تسوق", "شراء").any(category::contains) -> "shopping"
            listOf("entertainment", "game", "cinema", "movie", "fun", "divertissement", "ترفيه").any(category::contains) -> "entertainment"
            listOf("cash", "wallet", "pocket", "espèces", "نقد", "كاش").any(account::contains) -> "cash"
            else -> "custom"
        }
        val rawLabel = categoryName?.takeIf { it.isNotBlank() } ?: accountName?.takeIf { it.isNotBlank() } ?: "this category"
        val categoryLabel = FinanceUiText.category(rawLabel, "", language)
        val lines = dialogues(language, group, categoryLabel)
        val recent = prefs.getString("poppy_recent_jokes", "").orEmpty().split('|').filter(String::isNotBlank)
        val choice = lines.filterNot { it.id in recent }.ifEmpty { lines }.random(Random(System.nanoTime()))
        prefs.edit().putString("poppy_recent_jokes", (listOf(choice.id) + recent).take(5).joinToString("|")).apply()
        return choice.text
    }

    private fun dialogues(language: AssistantLanguage, group: String, category: String): List<Dialogue> {
        val lang = when {
            language == AssistantLanguage.FRENCH -> "fr"
            language == AssistantLanguage.DARIJA -> "darija"
            FinanceUiText.isArabic(language) -> "ar"
            else -> "en"
        }
        val en = when (group) {
            "salary" -> listOf("Wait… is this all you got? We need to talk to your boss!", "Salary day! I blinked and half of it disappeared.", "A paycheck! Let’s give it a name before the bills adopt it.", "Nice deposit. I’ll guard it while you pretend not to spend it.", "Is this the whole salary? I brought a calculator and concerns.")
            "cash" -> listOf("I think your pocket is broken. Where’s all the money going?", "Cash again? Your wallet needs a tracking device.", "I checked your pocket. The money must be very shy.", "Your cash is playing hide and seek. It’s winning.", "Pocket check: receipts, lint, and one suspiciously missing paycheck.")
            "food" -> listOf("Are we feeding you or an entire football team?", "That meal was delicious. Your budget is still chewing on it.", "I’d ask for a bite, but apparently I’m on a strict budget.", "Another food run? My snack radar is officially worried.", "Your stomach has excellent taste and expensive hobbies.")
            "shopping" -> listOf("Another purchase? Should I start looking for a second job?", "A new thing! Your old things are asking what they did wrong.", "The cart has been checked out. Your budget would like a word.", "Shopping again? I’ll update my résumé while you browse.", "That looked important. The other twelve bags said the same thing.")
            "savings" -> listOf("Finally! Some money I don’t have to chase!", "Savings are growing. I’m framing this moment.", "You saved money! I’m telling the other coins to behave.", "A deposit for future-you. Future-you says thanks.", "Look at that balance go. I may actually get a toy someday.")
            "bills" -> listOf("Oh great, the monthly robbery!", "The bills arrived. They never even knock.", "Paid another bill. I’m starting a support group for wallets.", "Utilities: the subscription nobody remembers signing up for.", "That bill was rude. I hope you at least got a receipt.")
            "transport" -> listOf("Have you considered walking? I do it for free!", "Another ride? My paws are available at no charge.", "Fuel costs are going places. Your wallet isn’t.", "I can navigate. The bus fare is still your problem.", "Your commute has a bigger budget than I do.")
            "coffee" -> listOf("At this point, you should own the coffee shop.", "Coffee number… I lost count before breakfast.", "That cup costs less than a nap. Have you tried a nap?", "You and coffee again. Should I introduce you properly?", "Your coffee habit has its own loyalty card and financial plan.")
            "entertainment" -> listOf("Living your best life while your wallet needs therapy!", "Fun night! Your budget may need a quiet morning.", "That was entertaining. The receipt had a dramatic ending.", "Your plans are thriving. Your wallet asked for a day off.", "Good memories, questionable math. Worth it?")
            "large_income" -> listOf("We’re rich! Quick, buy me something before the bills arrive!", "That’s a big deposit! I suddenly have expensive taste.", "Big money energy. I will remain calm after one tiny treat.", "We got paid! Let’s save a little before I start shopping.", "A serious income! I knew my motivational speeches worked.")
            "low_balance" -> listOf("Should I start selling my toys?", "Your balance is looking shy. Shall we check the spending?", "I’m not panicking. I’m just hiding my tiny piggy bank.", "Wallet check: we may need a budget and a snack.", "That balance could use a friend. Maybe savings?")
            "income" -> listOf("Money came in! I heard the wallet make a happy noise.", "Nice, a little boost. I’ll keep an eye on it.", "New income! Let’s give some of it a job called savings.", "A deposit! My tiny paws salute you.", "Good news for the balance. I approve this plot twist.")
            "habit" -> listOf("${category} again? I’m noticing a pattern. Should we give it a budget?", "You’ve visited ${category} a lot this month. I’m starting to recognize the cashier.", "${category} is becoming a regular guest in your wallet.", "A few more ${category} trips and I’ll ask for a loyalty card.", "Your ${category} spending has a streak. Shall we set a limit together?")
            else -> listOf("Another ${category}? Should I add it to my list of your financial hobbies?", "${category} again! I’m learning your spending personality.", "I filed that under ‘you seemed very sure at the time.’", "A ${category} expense. Your budget and I will discuss it later.", "Interesting choice. My notes say this is becoming a pattern.")
        }
        val localized = when (lang) {
            "fr" -> when (group) {
                "salary" -> listOf("Attends… c’est tout ? Il faut parler à ton patron !", "Jour de paie ! J’ai cligné des yeux et la moitié a disparu.", "Un salaire ! Vite, protégeons-le des factures.")
                "cash" -> listOf("Ta poche est cassée ? Où passe tout cet argent ?", "Encore du liquide ? Ton portefeuille a besoin d’un GPS.", "J’ai vérifié ta poche : des tickets et beaucoup de mystère.")
                "food" -> listOf("On te nourrit ou on nourrit toute une équipe ?", "Ton repas était délicieux. Ton budget le digère encore.", "Ton estomac a très bon goût… et des loisirs coûteux.")
                "shopping" -> listOf("Encore un achat ? Je cherche un deuxième travail ?", "Le panier est validé. Ton budget veut te parler.", "Tes anciens achats demandent ce qu’ils ont fait de mal.")
                "savings" -> listOf("Enfin ! De l’argent que je n’ai pas à poursuivre !", "L’épargne grandit. Je vais encadrer ce moment.", "Tu as économisé ! Les pièces sont fières de toi.")
                "bills" -> listOf("Super, le racket mensuel !", "Les factures sont là. Elles ne frappent jamais.", "Encore une facture. Je lance un groupe de soutien pour portefeuilles.")
                "transport" -> listOf("Tu as pensé à marcher ? Moi, je le fais gratuitement !", "Encore un trajet ? Mes pattes sont gratuites.", "Le carburant avance. Ton portefeuille, moins.")
                "coffee" -> listOf("À ce stade, tu devrais acheter le café !", "Encore un café ? Je commence à compter.", "Toi et le café, vous devriez vous présenter officiellement.")
                "entertainment" -> listOf("Tu profites de la vie, ton portefeuille cherche un psy !", "Belle soirée ! Ton budget voudrait un matin calme.", "De bons souvenirs et des calculs douteux. Ça valait le coup ?")
                "large_income" -> listOf("On est riches ! Achète-moi un jouet avant les factures !", "Gros dépôt ! J’ai soudain des goûts de luxe.", "Belle rentrée d’argent ! On en met un peu de côté ?")
                "low_balance" -> listOf("Je devrais vendre mes jouets ?", "Ton solde est timide. On regarde les dépenses ?", "Je ne panique pas… je cache juste ma tirelire.")
                "income" -> listOf("De l’argent est arrivé ! Le portefeuille a souri.", "Joli petit coup de pouce. Je garde un œil dessus.", "Une rentrée ! Donnons un travail à une partie : l’épargne.")
                "habit" -> listOf("Encore ${category} ? Je remarque une habitude. On fixe un budget ?", "Tu as beaucoup dépensé dans ${category} ce mois-ci. Je reconnais presque la caisse.", "${category} devient une habituée de ton portefeuille.")
                else -> listOf("Encore ${category} ? Je note tes habitudes financières.", "Une dépense ${category}. Ton budget et moi en reparlerons.", "Je classe ça dans les idées qui semblaient excellentes sur le moment.")
            }
            "darija" -> when (group) {
                "salary" -> listOf("تسنا… هادا هو كلشي؟ خاصنا نهضرو مع الباطرون ديالك!", "نهار الخلصة! رمشت بعيني ونصها مشى.", "دخلات الخلصة، دابا نحميها من الفواتير.")
                "cash" -> listOf("واش جيبك مخروم؟ فين كيمشي هاد الفلوس كاملين؟", "الكاش تاني؟ المحفظة ديالك خاصها GPS.", "قلبت فجيبك: غير الوراق والغموض.")
                "food" -> listOf("واش كتغدي راسك ولا فرقة ديال الكورة كاملة؟", "الماكلة بنينة، والميزانية باقي كتهضم فيها.", "كرشك عندها ذوق زوين ومصاريف غالية.")
                "shopping" -> listOf("شريتي تاني؟ نقلب ليك على خدمة ثانية؟", "الكارطونة تخلصات، والميزانية باغا تهضر معاك.", "الحوايج لي شريتي قبل كيسولو شنو دارو ليك.")
                "savings" -> listOf("أخيرا! فلوس ما خاصنيش نجري وراها!", "التوفير كيزيد. غادي نحتافظ بهاد اللحظة.", "وفرتي الفلوس! حتى القطع فرحانين بيك.")
                "bills" -> listOf("آه زوين، الشفارة ديال كل شهر!", "الفواتير وصلو، عمرهم كيدقو الباب.", "خلصنا فاتورة أخرى… خاصنا مجموعة دعم للمحافظ.")
                "transport" -> listOf("ما فكرتيش تمشي على رجليك؟ أنا كنمشي ببلاش!", "طاكسي تاني؟ رجليا موجودين ومجانيين.", "المازوط طالع، والفلوس ديالك هابطة.")
                "coffee" -> listOf("دابا خاصك تشري القهوة كاملة!", "قهوة أخرى؟ وليت كنحسب.", "نتا والقهوة خاصكم تتعارفو مزيان.")
                "entertainment" -> listOf("كتعيش حياتك، والمحفظة خاصها طبيب نفسي!", "سهرة زوينة! الميزانية باغا صباح هادئ.", "ذكريات زوينة وحسابات مشكوك فيها. كانت تستاهل؟")
                "large_income" -> listOf("ولينا غنيان! شري ليا شي لعبة قبل ما يجيو الفواتير!", "دخل كبير! حتى أنا ولى عندي ذوق غالي.", "فلوس مزيانة دخلات! نخبيو منها شوية؟")
                "low_balance" -> listOf("واش نبدا نبيع اللعب ديالي؟", "الرصيد ديالك خجول، نشوفو المصاريف؟", "ما خايفش… غير مخبي الحصالة ديالي.")
                "income" -> listOf("دخلات الفلوس! المحفظة ضحكات.", "دفعة زوينة، غادي نبقى مراقبها.", "دخل جديد! نخدمو شوية منو فالتوفير.")
                "habit" -> listOf("${category} تاني؟ بديت كنلاحظ العادة. نديرو ليها ميزانية؟", "صرفتي بزاف على ${category} هاد الشهر، وليت عارف مول الحانوت.", "${category} ولات زبونة دائمة عند المحفظة ديالك.")
                else -> listOf("${category} تاني؟ غادي نكتب عاداتك ديال الفلوس.", "مصروف ديال ${category}. الميزانية وأنا غادي نعاودو نهضرو عليه.", "نسجلها فخانة الحوايج لي بانوا فكرة زوينة فداك الوقت.")
            }
            "ar" -> when (group) {
                "salary" -> listOf("لحظة… هل هذا كل ما حصلت عليه؟ يجب أن نتحدث مع مديرك!", "يوم الراتب! رمشت واختفى نصفه.", "وصل الراتب، فلنحمِه من الفواتير.")
                "cash" -> listOf("هل جيبك مثقوب؟ أين تذهب كل هذه الأموال؟", "نقد مرة أخرى؟ محفظتك تحتاج إلى جهاز تتبع.", "تفقدت جيبك: إيصالات وغموض كثير.")
                "food" -> listOf("هل نطعمك أم نطعم فريق كرة قدم كاملًا؟", "كان الطعام لذيذًا، وميزانيتك ما زالت تهضمه.", "معدتك ذوقها رائع وهواياتها مكلفة.")
                "shopping" -> listOf("شراء آخر؟ هل أبحث عن وظيفة ثانية؟", "تم الدفع! ميزانيتك تريد التحدث معك.", "مشترياتك السابقة تسأل ماذا فعلت لتستبدلها.")
                "savings" -> listOf("أخيرًا! مال لا أحتاج إلى مطاردته!", "الادخار ينمو. سأخلّد هذه اللحظة.", "ادخرت المال! حتى العملات فخورة بك.")
                "bills" -> listOf("رائع، سطو كل شهر!", "الفواتير وصلت، ولا تطرق الباب أبدًا.", "فاتورة أخرى… أؤسس مجموعة دعم للمحافظ.")
                "transport" -> listOf("هل فكرت في المشي؟ أنا أمشي مجانًا!", "رحلة أخرى؟ لدي أقدام مجانية.", "الوقود يتحرك صعودًا، ومحفظتك تهبط.")
                "coffee" -> listOf("في هذه المرحلة، عليك شراء المقهى!", "قهوة أخرى؟ بدأت أفقد العد.", "أنت والقهوة تحتاجان إلى تعارف رسمي.")
                "entertainment" -> listOf("تعيش أفضل أيامك ومحفظتك تحتاج إلى علاج!", "سهرة جميلة! ميزانيتك تريد صباحًا هادئًا.", "ذكريات جميلة وحسابات مشكوك فيها. هل تستحق؟")
                "large_income" -> listOf("صرنا أغنياء! اشترِ لي لعبة قبل وصول الفواتير!", "إيداع كبير! أصبحت أحب الأشياء الفاخرة فجأة.", "دخل كبير! لنضع جزءًا منه في الادخار.")
                "low_balance" -> listOf("هل أبدأ ببيع ألعابي؟", "رصيدك خجول. هل نراجع المصاريف؟", "أنا لا أذعر… أخفي حصّالتي فقط.")
                "income" -> listOf("وصل المال! سمعت المحفظة تضحك.", "دفعة جيدة، سأراقبها.", "دخل جديد! لنجعل جزءًا منه يعمل في الادخار.")
                "habit" -> listOf("${category} مرة أخرى؟ بدأت ألاحظ نمطًا. هل نضع ميزانية؟", "أنفقت كثيرًا على ${category} هذا الشهر. بدأت أتعرف على البائع.", "أصبحت ${category} زائرًا دائمًا لمحفظتك.")
                else -> listOf("${category} مرة أخرى؟ بدأت أتعلم عاداتك المالية.", "مصروف ${category}. سنتحدث عنه أنا وميزانيتك لاحقًا.", "أسجل هذا ضمن الأفكار التي بدت ممتازة وقتها.")
            }
            else -> emptyList()
        }
        return (localized.ifEmpty { en }).mapIndexed { index, text -> Dialogue("$lang:$group:$index", text) }
    }

    private fun normalized(value: String): String = Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
}
