# Ödev Takip Uygulaması

Öğrencilerin ödevlerini ekleyip tamamlanma durumlarını takip edebileceği basit bir web uygulaması. Proje; Java web geliştirme, JUnit, entegrasyon ve Selenium testleri, yapay zekâ destekli test ajanı ve CI/CD akışını birlikte gösterir.

## Teknolojiler

- Java 21, Spring Boot 4.2, Maven
- Spring MVC ve Thymeleaf web arayüzü
- Spring Data JPA ve H2 veritabanı
- JUnit 5 ve Mockito birim testleri
- Selenium 4 ile tarayıcı üzerinden E2E testleri
- Python standart kütüphanesiyle AI test ajanı
- GitHub Actions CI/CD, Docker ve Render dağıtım tanımı

## Uygulamayı çalıştırma

Java 21 ve Maven gereklidir.

```powershell
mvn spring-boot:run
```

Uygulama `http://localhost:8080` adresinde açılır. Ödev ekleme, listeleme, tamamlandı işaretleme ve silme özellikleri bulunur. REST API uçları `/api/tasks` altındadır.

## Test aşamalarını yerelde çalıştırma

```powershell
mvn test
mvn -Pintegration verify
mvn -Pe2e verify
```

E2E testi Chrome tarayıcısını Selenium Manager ile açar. CI ortamında Chrome GitHub Actions tarafından kurulur.

AI test ajanını çalıştırmak için önce uygulamayı başlatın, sonra:

```powershell
python scripts/ai_test_agent.py
```

`AI_API_KEY` tanımlanırsa ajan OpenAI uyumlu bir sohbet tamamlama API'sinden izin verilen senaryoları seçmesini ister. `AI_BASE_URL` ve `AI_MODEL` değişkenleri sağlayıcıyı seçer. API anahtarı olmadan dört temel API senaryosu güvenli yerel yedek planla çalıştırılır. Sonuç `ai-agent-report.json` dosyasına yazılır.

### Yerel Ollama kullanımı

Ollama sunucusu bilgisayarda çalışırken, PowerShell'de kurulu model adını `ollama list` ile görün. Uygulama bir terminalde çalışırken ikinci terminalde:

```powershell
$env:AI_BASE_URL = "http://localhost:11434/v1"
$env:AI_MODEL = "MODEL_ADI"
python scripts/ai_test_agent.py
```

`MODEL_ADI` yerine `ollama list` çıktısındaki adı yazın. Yerel Ollama için API anahtarı gerekmez. GitHub Actions'ın bulut çalışanı sizin bilgisayarınızdaki `localhost` adresine erişemez; bu ayarlar yerelde kullanım içindir. CI'da gerçek model kullanmak için çalışanın erişebildiği bir API adresi ve `AI_API_KEY` secret'ı gerekir.

## CI/CD sırası

GitHub'a `main` veya `master` dalına push ya da pull request açılmasıyla şu işler sırayla çalışır:

1. Build
2. JUnit birim testleri
3. API entegrasyon testleri
4. Selenium E2E testleri
5. AI Agent API testleri ve rapor
6. Başarılı `main` push işleminden sonra deploy

Her iş önceki işin başarılı olmasına bağlıdır; hata olursa sonraki test ve deploy işleri çalışmaz.

## AI Agent ayarları

GitHub deposunda **Settings → Secrets and variables → Actions** bölümünde:

- `AI_API_KEY` adında bir secret ekleyin.
- İsteğe bağlı `AI_BASE_URL` ve `AI_MODEL` repository variable değerlerini ekleyin.

Model sadece izin verilen dört senaryo adından seçim yapar. Ajanın çalıştırabileceği API çağrıları bu kod içinde sınırlandırılmıştır; model doğrudan rastgele URL veya komut çalıştıramaz.

## Deploy

`render.yaml` ve `Dockerfile` Render için yapılandırılmıştır. Önce GitHub deposunu Render'a bağlayıp Blueprint üzerinden servisi oluşturun. Ardından Render servis ayarlarından Deploy Hook URL üretin ve GitHub deposunda `RENDER_DEPLOY_HOOK_URL` secret olarak saklayın. Başarılı `main` pipeline'ı deploy hook'u çağırır.

Demo varsayılan olarak bellek içi H2 kullanır; servis yeniden başladığında ödev kayıtları sıfırlanır. Kalıcı kullanım için Render PostgreSQL ekleyip veritabanı ayarlarını tanımlamak gerekir.

## Proje kaydı

- **Proje adı:** Ödev Takip Uygulaması
- **Açıklama:** Öğrencilerin ödevlerini ekleyip tamamlanma durumlarını takip edebileceği basit bir web uygulaması.
- **GitHub:** Repo oluşturulunca Excel'deki bağlantı alanına ekleyin.
