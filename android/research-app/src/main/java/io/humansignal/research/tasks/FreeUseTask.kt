package io.humansignal.research.tasks

import android.graphics.Typeface
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ListView
import android.widget.TextView
import io.humansignal.research.Marks
import io.humansignal.research.R
import io.humansignal.research.Task
import io.humansignal.research.add
import io.humansignal.research.button
import io.humansignal.research.column
import io.humansignal.research.dp
import io.humansignal.research.label
import io.humansignal.research.scroll
import io.humansignal.research.title

/** T7 Serbest kullanım: 60 saniye boyunca bir haber listesinde serbest gezinme; 1 deneme. */
class FreeUseTask : Task("t7", "free_use", "Serbest kullanım", 1) {
    private var container: FrameLayout? = null
    private var endAt = 0L
    private val ticker = object : Runnable {
        override fun run() {
            val c = container ?: return
            val left = ((endAt - SystemClock.uptimeMillis()) / 1000).coerceAtLeast(0)
            host.setInstruction("Haberlerde serbestçe gezinin. Kalan süre: $left sn")
            if (left <= 0) { container = null; host.trialEnded("ok"); return }
            c.postDelayed(this, 1000)
        }
    }

    override fun startTrial(trial: Int, container: FrameLayout) {
        this.container = container
        endAt = SystemClock.uptimeMillis() + DURATION_MS
        showList()
        container.post { host.trialStarted(mapOf("duration_s" to (DURATION_MS / 1000).toString())); ticker.run() }
    }

    private fun showList() {
        val c = container ?: return
        c.removeAllViews()
        Marks.screen("t7_list")
        val ctx = c.context
        val list = ListView(ctx).apply {
            id = R.id.task_t7_list; contentDescription = "task_t7_list"
            adapter = object : BaseAdapter() {
                override fun getCount() = NEWS.size
                override fun getItem(p: Int) = p
                override fun getItemId(p: Int) = p.toLong()
                // Büyük başlık + geniş satır: 21 haber birkaç ekran boyu tutar, listede de kaydırma/fling oluşur.
                override fun getView(p: Int, convert: View?, parent: ViewGroup): View =
                    ((convert as? TextView) ?: TextView(ctx).apply {
                        textSize = 24f
                        setTypeface(typeface, Typeface.BOLD)
                        setLineSpacing(0f, 1.15f)
                        setPadding(ctx.dp(16), ctx.dp(28), ctx.dp(16), ctx.dp(28))
                    }).apply {
                        text = "${p + 1}. ${NEWS[p].title}"
                        contentDescription = "task_t7_item_${p + 1}"
                    }
            }
            setOnItemClickListener { _, _, pos, _ -> showDetail(pos) }
        }
        c.addView(list, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
    }

    private fun showDetail(pos: Int) {
        val c = container ?: return
        c.removeAllViews()
        Marks.screen("t7_detail")
        val ctx = c.context
        val item = NEWS[pos]
        c.addView(ctx.scroll(ctx.column(0) {
            add(ctx.button(R.id.task_t7_back, "task_t7_back", "← Geri") { showList() })
            add(ctx.title(item.title))
            add(ctx.label(item.paragraphs.joinToString("\n\n"), 18f).apply { setLineSpacing(0f, 1.2f) })
        }))
    }

    override fun cleanup() {
        container?.removeCallbacks(ticker)
        container = null
    }

    /** Kaydırma/okuma davranışını gözlemlemek için kullanılan örnek haber; gövde metinleri gerçek bir yayından alıntı değildir. */
    private class NewsItem(val title: String, vararg val paragraphs: String)

    private companion object {
        const val DURATION_MS = 60_000L

        // Her haberin kendine ait, birkaç paragraflık gövdesi var: detay ekranında da kaydırma gerçekleşir.
        val NEWS = listOf(
            // Spor (UEFA Şampiyonlar Ligi 6. hafta sonuçları temel alınmıştır)
            NewsItem(
                "[Spor] Fenerbahçe, Avusturya deplasmanında LASK ile 2-2 berabere kaldı",
                "UEFA Şampiyonlar Ligi 6. haftasında Fenerbahçe, deplasmanda karşılaştığı Avusturya ekibi LASK ile 2-2 " +
                    "berabere kaldı. Sarı-lacivertliler bu sonuçla puanını 9'a yükseltti.",
                "Karşılaşmanın ardından açıklama yapan Matteo Guendouzi, maçı kazanabileceklerini düşündüklerini ve " +
                    "alınan sonuçtan dolayı hayal kırıklığı yaşadıklarını ifade etti. Oyuncular, deplasmanda alınan bir " +
                    "puanın yine de sıralama yarışında önemli olduğunu vurguladı.",
                "Yeni formatta lig aşamasını ilk sekizde tamamlayan takımlar doğrudan son 16 turuna yükselirken, 9 ile " +
                    "24. sıralar arasındaki takımlar play-off oynuyor. Fenerbahçe'nin sezon başında açıkladığı hedef, " +
                    "en azından ilk 24 içinde yer alarak turnuvada yoluna devam etmek.",
                "Lig aşamasında iki maç kalırken sarı-lacivertliler, kalan karşılaşmalardan alacağı puanlarla " +
                    "sıralamadaki yerini sağlamlaştırmayı amaçlıyor. Takım, Avrupa'daki bir sonraki maçına kadar yurt " +
                    "içindeki lig ve kupa maçlarıyla temposunu korumaya çalışacak.",
            ),
            NewsItem(
                "[Spor] Şampiyonlar Ligi'nde nefes kesen mücadele: AEK 3-3 Galatasaray",
                "UEFA Şampiyonlar Ligi 6. haftasında Galatasaray, deplasmanda karşılaştığı Yunanistan temsilcisi AEK " +
                    "ile 3-3 berabere kaldı. Galatasaray bu sonuçla puanını 10'a, AEK ise 4'e yükseltti.",
                "Altı gollü mücadele baştan sona yüksek tempoda geçti ve iki takım da birçok gol pozisyonu buldu. " +
                    "Maçın ardından teknik direktör Okan Buruk, hakem kararlarına tepki göstererek deplasmanda alınan " +
                    "bir puanın değerli olduğunu söyledi.",
                "Sarı-kırmızılılar, sezon başından bu yana lig aşamasını ilk sekizde bitirerek doğrudan son 16 turuna " +
                    "kalmayı hedefliyor. 10 puana ulaşan Galatasaray, kalan iki maçta alacağı sonuçlarla bu hedefe " +
                    "ulaşmak için yarışmaya devam edecek.",
                "Takım, kısa bir dinlenmenin ardından yurt içindeki maçlarına hazırlanmaya başlayacak. Teknik heyet, " +
                    "Avrupa'daki kalan iki maç öncesinde kadroyu taze tutmak için rotasyona gidebilir.",
            ),
            NewsItem(
                "[Spor] Bayer Leverkusen-Beşiktaş maçı bu akşam TRT 1'de",
                "Temsilcimiz Beşiktaş, UEFA Avrupa Ligi'nin 6. haftasında bugün deplasmanda Almanya ekibi Bayer " +
                    "Leverkusen'le karşı karşıya geliyor. TRT 1, tabii ve TRT Radyo 1'den canlı yayınlanacak " +
                    "karşılaşma saat 23.00'te başlıyor.",
                "Maç öncesinde açıklama yapan teknik direktör Vincenzo Italiano, savunmada iyi bir oyun ortaya " +
                    "koymaları gerektiğini ve Avrupa Ligi'ndeki hedefleri için önümüzdeki maçlardan puan almaları " +
                    "gerektiğini belirtti.",
                "Siyah-beyazlı futbolcu Fabio Miretti de kazanmak için ellerinden gelenin en iyisini yapacaklarını " +
                    "söyledi. Beşiktaş, kadrosunda bazı kritik eksiklerle çıkacağı zorlu deplasman öncesi " +
                    "hazırlıklarını tamamladı.",
                "Avrupa Ligi'nde de lig aşamasının ardından ilk sekiz doğrudan son 16'ya, sonraki sıralardaki takımlar " +
                    "ise play-off turuna kalıyor. Beşiktaş, bu maçtan alacağı sonuçla sıralamadaki konumunu " +
                    "iyileştirmeyi amaçlıyor.",
            ),
            NewsItem(
                "[Spor] Emirates'te unutulmaz gece: Declan Rice ve Arsenal, Real Madrid'i dağıttı",
                "8 Nisan 2025'te Arsenal, UEFA Şampiyonlar Ligi çeyrek final ilk maçında Real Madrid'i Declan Rice'ın " +
                    "serbest vuruş dublesi ve Mikel Merino'nun golüyle 3-0 mağlup etmişti.",
                "Rice'ın kısa aralıklarla attığı iki serbest vuruş golü, Emirates Stadyumu'nda büyük bir coşku yarattı " +
                    "ve turnuvanın en çok konuşulan anlarından biri oldu. Merino'nun golüyle fark üçe çıktı ve Arsenal " +
                    "rövanş öncesinde büyük bir avantaj elde etti.",
                "İspanya'daki rövanşta da galip gelen Arsenal, toplam skorla rakibini eleyerek yarı finale yükseldi. " +
                    "Bu eşleşme, kulübün Avrupa'daki son yıllarının en önemli sonuçlarından biri olarak gösteriliyor.",
                "Şampiyonlar Ligi'nde lig aşaması sürerken taraftarlar, o gece gibi unutulmaz maçların bu sezon da " +
                    "yaşanmasını bekliyor. Eleme turlarının kurası, lig aşamasının tamamlanmasının ardından çekilecek.",
            ),
            // Teknoloji - Girişimler
            NewsItem(
                "[Teknoloji-Girişimler] Yerli girişim HiCCUP, 42 milyon dolar yatırım aldı",
                "İstanbul merkezli HiCCUP, perakende markalarının uluslararası pazarlara açılmasına yönelik geliştirdiği " +
                    "ticaret altyapısıyla toplam 42 milyon dolar erken aşama yatırım aldı.",
                "Balderton ve Bek Ventures'ın liderlik ettiği yatırım turuna Atlantic Labs gibi başka yatırımcılar da " +
                    "katıldı. Tur, Türkiye çıkışlı girişimlerin erken aşamada aldığı en büyük yatırımlar arasında yer " +
                    "alıyor.",
                "HiCCUP'un sunduğu altyapı; markaların farklı ülkelerde satış yapabilmesi için ödeme, lojistik, gümrük " +
                    "ve iade gibi süreçleri tek bir yerden yönetmesini hedefliyor. Böylece markaların yurt dışına " +
                    "açılırken her pazar için ayrı ekip ve sistem kurma ihtiyacının azalması amaçlanıyor.",
                "Şirket, yeni kaynağı ürün geliştirmeye ve yeni pazarlara açılmaya ayırmayı planlıyor. Sektör " +
                    "temsilcileri, sınır ötesi e-ticaretin büyümesiyle bu tür altyapı şirketlerine olan ilginin " +
                    "artacağını değerlendiriyor.",
            ),
            NewsItem(
                "[Teknoloji-Girişimler] Canva, yapay zeka maliyetlerini %90 azaltan yeni asistanı Cora'yı tanıttı",
                "Canva, yapay zeka destekli tasarım araçlarının işletme maliyetini yaklaşık yüzde 90 azaltmayı " +
                    "hedefleyen yeni asistanı Cora'yı tanıttı.",
                "Şirket, Cora'nın kullanıcıların tasarım taleplerini daha az hesaplama kaynağıyla yerine getirmek için " +
                    "geliştirildiğini belirtiyor. Bu yaklaşımın, yapay zeka özelliklerinin daha geniş bir kullanıcı " +
                    "kitlesine sunulmasını kolaylaştırması bekleniyor.",
                "Yapay zeka modellerinin çalıştırma maliyeti, tasarım ve içerik platformları için önemli bir gider " +
                    "kalemi haline gelmiş durumda. Bu nedenle birçok şirket, aynı işi daha verimli yapan küçük ve " +
                    "özelleşmiş modellere yöneliyor.",
                "Canva, yeni asistanın önümüzdeki dönemde farklı ürünlerine de entegre edileceğini açıkladı. Küçük " +
                    "işletmelerin ve bireysel kullanıcıların, bu sayede yapay zeka destekli tasarıma daha kolay " +
                    "erişebileceği belirtiliyor.",
            ),
            NewsItem(
                "[Teknoloji-Girişimler] Google'dan görselleri katmanlara ayıran yeni görsel üretim modeli: Nano Banana 3",
                "Google, görselleri ayrı katmanlara ayırarak düzenlemeyi kolaylaştıran yeni görsel üretim modeli Nano " +
                    "Banana 3'ü duyurdu.",
                "Model, bir görselin arka planını, içindeki nesneleri ve metin alanlarını ayrı katmanlar olarak " +
                    "ele alabiliyor. Bu sayede kullanıcılar görselin tamamını yeniden üretmeden yalnızca belirli bir " +
                    "bölümü değiştirebiliyor.",
                "Katmanlı düzenleme, tasarımcıların klasik görsel düzenleme programlarında alışık olduğu bir çalışma " +
                    "biçimi. Yapay zeka ile üretilen görsellerde bu özelliğin sunulması, profesyonel kullanım için " +
                    "önemli bir adım olarak değerlendiriliyor.",
                "Google, modelin kademeli olarak farklı ürün ve hizmetlerine ekleneceğini belirtti. Geliştiricilerin " +
                    "de modele ilerleyen dönemde programlama arayüzü üzerinden erişebilmesi bekleniyor.",
            ),
            NewsItem(
                "[Teknoloji-Girişimler] SİPER-1D füzesi TCG İstanbul'dan başarıyla ateşlendi",
                "Türkiye'nin yerli uzun menzilli hava savunma füzesi SİPER-1D, TCG İstanbul fırkateyninden yapılan " +
                    "atışta başarıyla ateşlendi.",
                "Test atışı, kara konuşlu olarak geliştirilen sistemin deniz platformlarına uyarlanması açısından " +
                    "önemli bir aşama olarak görülüyor. Gemiden yapılan atışlar, hava savunmasının denizde de yerli " +
                    "imkânlarla sağlanmasına yönelik çalışmaların bir parçası.",
                "TCG İstanbul, milli imkânlarla inşa edilen fırkateyn projesinin ilk gemisi olarak donanmaya " +
                    "katılmıştı. Gemide kullanılan sistemlerin önemli bir bölümü yerli şirketler tarafından " +
                    "geliştiriliyor.",
                "Yetkililer, testlerin önümüzdeki dönemde farklı senaryolarla süreceğini belirtiyor. Savunma sanayii " +
                    "temsilcileri, bu tür başarılı atışların ihracat görüşmelerinde de olumlu etki yaratacağını " +
                    "değerlendiriyor.",
            ),
            // Kültür - Sanat
            NewsItem(
                "[Kültür-Sanat] Oscar törenleri Disney'den YouTube'a geçiyor",
                "Sinema Sanatları ve Bilimleri Akademisi'nin perşembe günü yayımladığı mali rapora göre Oscar " +
                    "töreninin yayın hakları önümüzdeki dönemde Disney'den YouTube'a geçiyor.",
                "Oscar töreni uzun yıllardır geleneksel televizyon kanalı üzerinden yayınlanıyordu. Yeni anlaşmayla " +
                    "törenin, izleyicilerin giderek daha fazla tercih ettiği dijital platformlarda daha geniş bir " +
                    "kitleye ulaşması hedefleniyor.",
                "Son yıllarda televizyon izleyici sayısının dalgalı seyretmesi, ödül törenlerinin yayın modellerini " +
                    "yeniden düşünmesine yol açtı. Birçok büyük organizasyon, genç izleyicilere ulaşmak için yayın " +
                    "stratejisini dijital kanallara kaydırıyor.",
                "Akademi, değişikliğin tören formatına nasıl yansıyacağına ilişkin ayrıntıları ilerleyen dönemde " +
                    "paylaşacağını açıkladı. Sinema dünyası, yeni yayın modelinin izleyici sayılarını nasıl " +
                    "etkileyeceğini merakla bekliyor.",
            ),
            NewsItem(
                "[Kültür-Sanat] TRT ortak yapımları Altın Küre Ödülleri'nde 6 dalda aday gösterildi",
                "TRT'nin ortak yapımcısı olduğu projeler, bu yılki Altın Küre Ödülleri'nde altı dalda aday gösterildi.",
                "Adaylıklar, uluslararası ortak yapım modelinin Türk kurumlarına sağladığı görünürlüğe dikkat çekiyor. " +
                    "Ortak yapımlar, farklı ülkelerden yapım şirketlerinin bütçe ve uzmanlıklarını bir araya getirerek " +
                    "daha geniş kitlelere ulaşmayı amaçlıyor.",
                "Altın Küre Ödülleri, ödül sezonunun ilk büyük durakları arasında yer alıyor ve sinema çevrelerinde " +
                    "Oscar yarışının habercisi olarak görülüyor. Bu nedenle adaylıklar, yapımların uluslararası " +
                    "dağıtım şansını da artırabiliyor.",
                "Kazananların açıklanacağı tören, yılın ilk aylarında düzenlenecek. TRT, ortak yapım projelerini " +
                    "önümüzdeki dönemde de sürdürmeyi planladığını belirtiyor.",
            ),
            NewsItem(
                "[Kültür-Sanat] Kitap fuarında yazarlar okurlarla imza günlerinde buluştu",
                "Bu yılki kitap fuarında birçok yazar okurlarıyla imza günlerinde bir araya geldi.",
                "Fuar boyunca düzenlenen söyleşilerde yazarlar, yeni kitaplarının yazım süreçlerini ve edebiyat " +
                    "dünyasındaki güncel tartışmaları okurlarla paylaştı. Özellikle hafta sonu günlerinde salonlarda " +
                    "yoğunluk yaşandı.",
                "Çocuklara yönelik atölye çalışmaları ve okuma etkinlikleri de fuarın en çok ilgi gören bölümleri " +
                    "arasında yer aldı. Yayınevleri, fuar süresince birçok kitapta indirim uyguladı.",
                "Organizatörler, fuarın önümüzdeki yıl daha geniş bir alanda ve daha fazla yayınevinin katılımıyla " +
                    "düzenlenmesinin planlandığını açıkladı.",
            ),
            // Astroloji
            NewsItem(
                "[Astroloji] Haftanın burç yorumu: Bu hafta hangi burçlar şanslı?",
                "Bu haftaki burç yorumuna göre bazı burçlar iş ve ilişkilerinde olumlu gelişmeler yaşayabilir.",
                "Ateş grubundaki burçlar için hafta, yeni başlangıçlar ve cesur kararlar açısından verimli " +
                    "görünüyor. Toprak burçlarına ise maddi konularda temkinli davranmaları ve uzun vadeli planlara " +
                    "odaklanmaları öneriliyor.",
                "Hava grubundaki burçların sosyal çevrelerinde hareketli günler geçirebileceği, su burçlarının ise " +
                    "duygusal konularda iç sesini dinlemesinin faydalı olacağı belirtiliyor.",
                "Burç yorumları yalnızca eğlence amaçlı örnek içeriktir ve gerçek bir öngörü niteliği taşımaz.",
            ),
            NewsItem(
                "[Astroloji] Ay tutulmasının burçlara olası etkileri",
                "Astrologlara göre yaklaşan ay tutulması bazı burçların duygusal dengesini etkileyebilir.",
                "Astrolojide tutulmalar, kapanışların ve yeni dönemlerin habercisi olarak yorumlanıyor. Bu dönemde " +
                    "ani karar almaktan kaçınmak ve yarım kalmış işleri tamamlamak öneriliyor.",
                "Tutulmanın gerçekleştiği burç ve karşıt burcunun bu süreçten daha fazla etkileneceği, diğer burçların " +
                    "ise etkileri daha hafif hissedeceği belirtiliyor.",
                "İçerik, araştırma uygulamasında örnek olarak kullanılan kurgusal bir metindir.",
            ),
            // Ekonomi
            NewsItem(
                "[Ekonomi] TÜİK il bazında GSYH verilerini açıkladı: İstanbul zirvedeki yerini korudu",
                "TÜİK'in açıkladığı il bazlı gayrisafi yurt içi hasıla verilerine göre İstanbul, ekonomik büyüklük " +
                    "sıralamasında birinciliğini korudu.",
                "Sıralamada sanayi ve hizmet sektörlerinin güçlü olduğu illerin öne çıktığı görülüyor. Veriler, " +
                    "ekonomik faaliyetin büyük şehirlerde yoğunlaşmaya devam ettiğini ortaya koyuyor.",
                "Kişi başına düşen hasıla verilerinde ise sıralama farklılık gösterebiliyor. Nüfusu görece az olan " +
                    "ancak sanayi yatırımı yüksek olan bazı iller, kişi başı değerlerde üst sıralarda yer alıyor.",
                "Ekonomistler, il bazlı verilerin bölgesel kalkınma politikalarının planlanmasında önemli bir kaynak " +
                    "olduğunu vurguluyor.",
            ),
            NewsItem(
                "[Ekonomi] Turizmcilerden 2027 yılı için kur düzenlemesi ve uygun koşullu yenileme kredisi talebi",
                "Turizm sektörü temsilcileri, 2027 yılına hazırlık kapsamında döviz kuru düzenlemesi ve uygun koşullu " +
                    "yenileme kredisi talebinde bulundu.",
                "Sektör temsilcileri, artan maliyetler nedeniyle tesislerin rekabet gücünün azaldığını ve yabancı " +
                    "pazarlarda fiyat avantajının korunmasının zorlaştığını belirtiyor.",
                "Yenileme kredisi talebiyle, tesislerin sezon öncesinde bakım ve modernizasyon yatırımlarını " +
                    "gerçekleştirebilmesi amaçlanıyor. Temsilciler, bu yatırımların hizmet kalitesini doğrudan " +
                    "etkilediğini vurguluyor.",
                "Sektör, gelecek sezonun planlamasını şimdiden yapmaya başladı. Erken rezervasyon dönemine " +
                    "girilirken talep edilen düzenlemelerin zamanında hayata geçirilmesi bekleniyor.",
            ),
            // Oyun
            NewsItem(
                "[Oyun] Roblox, yapay zeka destekli build aracını ABD'de erişime açtı",
                "Roblox, yapay zeka destekli yeni bir build (inşa) aracını ABD'deki kullanıcıların erişimine açtı.",
                "Araç, kullanıcıların yazılı tarifler vererek oyun içi ortamlar, nesneler ve yapılar oluşturmasına " +
                    "imkân tanıyor. Böylece programlama ya da 3B modelleme bilgisi olmayan kullanıcıların da içerik " +
                    "üretmesi kolaylaşıyor.",
                "Platform, içerik üreticilerinin çalışmalarını hızlandırmayı ve daha fazla kullanıcıyı oyun " +
                    "geliştirmeye teşvik etmeyi hedefliyor. Aracın ilerleyen dönemde başka ülkelere de açılması " +
                    "bekleniyor.",
                "Şirket, yapay zeka ile üretilen içeriklerin de platformun güvenlik ve moderasyon kurallarına tabi " +
                    "olacağını belirtiyor.",
            ),
            NewsItem(
                "[Oyun] Rockstar Games, GTA 6 için yeni animasyon tekniklerini devreye aldı",
                "Rockstar Games'in GTA 6 animasyon ekibinden Mark Tennant, oyuna farklı karakter boyutları ve vücut " +
                    "tipleri eklemek için yeni animasyon tekniklerinin devreye alındığını açıkladı.",
                "Yeni yaklaşım, aynı animasyonların farklı vücut ölçülerine sahip karakterlerde doğal görünmesini " +
                    "sağlamayı amaçlıyor. Bu sayede oyundaki kalabalıkların ve yan karakterlerin daha çeşitli ve " +
                    "gerçekçi görünmesi hedefleniyor.",
                "Serinin önceki oyunlarında karakter animasyonları büyük ölçüde standart vücut tiplerine göre " +
                    "hazırlanıyordu. Yeni teknikler, hareket yakalama verilerinin farklı karakterlere uyarlanmasını " +
                    "kolaylaştırıyor.",
                "GTA 6, oyun dünyasının en çok beklenen yapımlarından biri olmaya devam ediyor. Oyuncular, " +
                    "geliştirme sürecine dair her yeni detayı yakından takip ediyor.",
            ),
            NewsItem(
                "[Oyun] Nintendo Switch 2 için kendi yapay zeka ölçekleme teknolojisi NDSR'ı geliştirdi",
                "Nintendo, Switch 2 için kendi geliştirdiği yapay zeka destekli görüntü ölçekleme teknolojisi NDSR'ı " +
                    "tanıttı.",
                "Teknoloji, konsolun Tensor çekirdeklerini kullanarak düşük çözünürlükte işlenen görüntüleri daha " +
                    "yüksek çözünürlükte gösterebiliyor. Bu yöntem, performanstan ödün vermeden görüntü kalitesini " +
                    "artırmayı hedefliyor.",
                "Benzer yapay zeka ölçekleme teknolojileri, bilgisayar oyunlarında uzun süredir kullanılıyor. " +
                    "Nintendo'nun kendi çözümünü geliştirmesi, konsolun donanımına daha iyi uyum sağlanması açısından " +
                    "önemli görülüyor.",
                "Şirket, NDSR desteğinin hem yeni hem de güncelleme alan oyunlarda kademeli olarak sunulacağını " +
                    "belirtiyor.",
            ),
            // Otomobil
            NewsItem(
                "[Otomobil] ABD'nin bağlantılı araç yasası Batılı otomotiv devlerini zorlayabilir",
                "ABD'de bağlantılı araçlara yönelik düzenleme, veri güvenliği gerekçesiyle bazı yabancı kaynaklı " +
                    "yazılım ve donanımlara kısıtlama getiriyor.",
                "Düzenleme, araçlardaki iletişim ve otonom sürüş sistemlerinde kullanılan bileşenlerin tedarik " +
                    "zincirini doğrudan etkileyebilir. Üreticilerin, uyum sağlamak için bazı parça ve yazılımları " +
                    "farklı tedarikçilerden temin etmesi gerekebilir.",
                "Sektör temsilcileri, bu sürecin üretim maliyetlerini artırabileceği ve yeni modellerin piyasaya " +
                    "çıkışını geciktirebileceği konusunda uyarıda bulunuyor.",
                "Otomotiv şirketleri, düzenlemenin uygulama takvimine göre tedarik stratejilerini yeniden " +
                    "planlamaya başladı.",
            ),
            NewsItem(
                "[Otomobil] Audi, Almanya'da 12 bin 500 kişiyi daha işten çıkarmayı planlıyor",
                "Audi, Almanya'daki operasyonlarında maliyet baskısı nedeniyle 12 bin 500 kişiyi daha işten " +
                    "çıkarmayı planladığını açıkladı.",
                "Şirket, kararın elektrikli araçlara geçiş sürecindeki yeniden yapılanmanın bir parçası olduğunu " +
                    "belirtiyor. Elektrikli araç üretimi, geleneksel motorlu araçlara göre daha az iş gücü " +
                    "gerektiriyor.",
                "Avrupa otomotiv sektörü, artan rekabet ve yüksek üretim maliyetleri nedeniyle zorlu bir dönemden " +
                    "geçiyor. Birçok üretici, verimliliği artırmak için benzer tasarruf programları uyguluyor.",
                "Sürecin çalışanlar üzerindeki etkilerine ilişkin ayrıntıların ilerleyen dönemde netleşmesi " +
                    "bekleniyor.",
            ),
            NewsItem(
                "[Otomobil] Ford Avrupa pazarında geriliyor: Köln fabrikası kapanıyor, Renault ile yeni ortaklık kuruluyor",
                "Ford'un Avrupa'daki pazar payı yüzde 2,6'ya gerileyerek BYD'nin gerisinde kaldı. Şirket, yaklaşık " +
                    "100 yıllık geçmişe sahip Köln fabrikasını kapatma kararı aldı.",
                "Ford, Avrupa'daki varlığını sürdürmek için Renault ile yeni bir ortaklık kuracağını açıkladı. " +
                    "Ortaklığın kapsamına ilişkin ayrıntıların ilerleyen dönemde paylaşılması bekleniyor.",
                "Çinli üreticilerin Avrupa pazarındaki payını hızla artırması, köklü markaları stratejilerini " +
                    "gözden geçirmeye zorluyor.",
                "Fabrikanın kapanış takvimi ve çalışanlar için öngörülen düzenlemelere ilişkin ayrıntıların " +
                    "ilerleyen haftalarda açıklanması bekleniyor.",
            ),
        )
    }
}
