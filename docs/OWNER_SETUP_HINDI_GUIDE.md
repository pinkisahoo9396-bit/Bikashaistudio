# BIKASH AI STUDIO — मालिक के लिए सरल हिंदी सेटअप गाइड (₹0.00 बजट सुरक्षा)
**Owner:** Bikash Kumar Naik | **Phase:** Tier 3.1.1 | **Budget Cap:** ₹0.00 (कोई पेड बिलिंग नहीं)

> **सबसे ज़रूरी सुरक्षा नियम (हमेशा लागू):**
> कभी भी अपना पासवर्ड, **OTP**, Google/GCP JSON Key, Hugging Face Token, या Bearer Token **चैट में पेस्ट न करें**।
> सभी सीक्रेट केवल ऐप के **Encrypted Vault**, **Hugging Face Space Secrets**, या **GitHub Repository Secrets** में ही डालें।

---

## भाग 1: फ्री क्लाउड GPU वर्कर चालू करें (₹0.00 — बिना क्रेडिट कार्ड)

### विकल्प A (सर्वश्रेष्ठ — बिना क्रेडिट कार्ड + स्थायी HTTPS): Hugging Face Spaces ZeroGPU
1. **Hugging Face खाता बनाएँ:** [huggingface.co/join](https://huggingface.co/join) पर अपना फ्री खाता बनाएँ *(पासवर्ड या OTP कभी चैट में न डालें और न किसी को भेजें)*।
2. **Gradio ZeroGPU Space बनाएँ:** **[huggingface.co/spaces](https://huggingface.co/spaces)** पर **Create new Space** चुनें → **Space SDK = Gradio** और **Hardware = ZeroGPU (Free, ₹0.00)** चुनें *(ध्यान: Docker SDK पर फ्री ZeroGPU नहीं मिलता)*।
3. **तैयार Deployment Files अपलोड करें:** इस प्रोजेक्ट का तैयार पैकेज **`BIKASH_TIER2_HF_ZEROGPU_SPACE_BUNDLE.zip`** खोलें (unzip करें) और उसमें मौजूद सभी फ़ाइलें (`README.md`, `requirements.txt`, `app.py`, `deploy/`, `tier2_worker/`) Space के Files टैब या `git push` से अपलोड करें।
4. **Authentication Secrets सेट करें:** BIKASH AI STUDIO ऐप में **AI CEO → Blocker Control Center → Owner Setup Assistant** खोलें और **Auto-Prepare Safe Setup (₹0.00)** दबाएँ (या अपने कंप्यूटर पर `python3 -c "import secrets; print(secrets.token_urlsafe(32))"` चलाएँ)। फिर Space की **Settings → Variables and Secrets → New Secret** में ये सेव करें:
   - Name: `TIER2_WORKER_AUTH_TOKENS` → Value: अपना 32+ अक्षरों का सुरक्षित टोकन
   - *(वैकल्पिक)* Name: `HF_TOKEN` → केवल Read-Only Hugging Face टोकन
5. **HTTPS Space URL प्राप्त करें:** जब Space स्टेटस **Running** हो जाए, तब ऊपर दाईं ओर **⋮ → Embed this Space** खोलें और **Direct URL** (`https://<username>-<space-name>.hf.space`) कॉपी करें।
6. **`TIER2_WORKER_URL` कॉन्फ़िगर करें:** ऐप के **Tier 2 GPU Control Center** में `TIER2_WORKER_URL` (`https://<username>-<space-name>.hf.space`) और अपना टोकन सेव करें।
7. **Live GPU Acceptance Probe चलाएँ:** ऐप में **Probe GPU** + **Verify Live GPU** दबाएँ, या अपने कंप्यूटर पर चलाएँ:
   ```bash
   TIER2_WORKER_URL="https://<username>-<space-name>.hf.space" \
   TIER2_WORKER_AUTH_TOKENS="<your-token>" \
   python3 tier2-cloud-worker/deploy/live_gpu_acceptance_probe.py
   ```
8. **Final Verification Report देखें:** ऐप के **Owner Setup Assistant → Final Verification Report** कार्ड या `tier323_live_gpu_evidence.json` में असली GPU नाम, उपलब्ध VRAM, Image/Video SHA-256 और ₹0.00 लागत की पुष्टि देखें। जब तक लाइव एंडपॉइंट से असली FLUX PNG और LTX-Video / Wan 2.1 MP4 नहीं बनती, सिस्टम ईमानदारी से `OWNER_SETUP_REQUIRED` या `BLOCKED` दिखाएगा।

### विकल्प B (खुद का NVIDIA GPU — ₹0.00 क्लाउड बिल):
- यदि आपके पास 12GB–24GB VRAM वाला NVIDIA कंप्यूटर है, तो `tier2-cloud-worker/Dockerfile` चलाकर **Cloudflare Tunnel** या **Caddy** के ज़रिए सुरक्षित `https://` URL जोड़ें।

### विकल्प C (अस्थायी प्रयोग केवल — स्थायी HTTPS नहीं):
- **Kaggle GPU (30 घंटे/सप्ताह Dual T4)** और **Google Colab Free (T4)** बिना कार्ड के फ्री हैं, पर ये केवल अस्थायी नोटबुक हैं — स्थायी HTTPS सर्वर नहीं।

### चेतावनी — Modal Starter ($30/माह फ्री क्रेडिट):
- Modal में **क्रेडिट कार्ड जोड़ना अनिवार्य** है। ₹0.00 बिना-कार्ड सुरक्षा के लिए Modal को तब तक चालू न करें जब तक मालिक स्पष्ट रूप से $0 ओवरएज लिमिट के साथ अनुमति न दें।

---

## भाग 2: GitHub Actions क्लाउड एंड्रॉइड एमुलेटर लैब (₹0.00 — बिना निजी फ़ोन)

1. Google AI Studio में **Settings → Push to GitHub** खोलें और अपने अधिकृत GitHub Repository से कनेक्ट करें।
2. कोड पुश होते ही `.github/workflows/phase57-supreme-cloud-android-lab.yml` अपने-आप चलेगा और ये सभी जाँच करेगा:
   - **Job 1:** Debug APK बिल्ड, SHA-256 हैश, और स्टैटिक सीक्रेट / Google Play Policy जाँच।
   - **Job 2:** सभी Android Unit, Robolectric, Tier 3, Tier 3.1, और Tier 3.1.1 टेस्ट।
   - **Job 3:** Python Cloud Worker यूनिट टेस्ट और `tier311_setup_preflight.py` ऑडिट।
   - **Job 4:** 72/72 Firestore Security Rules Emulator टेस्ट।
   - **Job 6 (KVM Android Emulator Matrix):** 8 अलग-अलग फ़ोन/टैबलेट/लो-मेमोरी प्रोफ़ाइल पर APK इंस्टॉल, `PHASE57_AUTO_RUN=true` लॉन्च, असली 30-सेकंड MediaCodec H.264/AAC MP4 रेंडर, ExoPlayer प्लेबैक, Scoped MediaStore Gallery जाँच और स्क्रीनशॉट्स + `qa57_ci_evidence.json` अपलोड।

---

## भाग 3: Firebase Test Lab रियल एंड्रॉइड फ़ोन टेस्टिंग (Spark Free — 5 रियल फ़ोन/दिन, ₹0.00)

*(ध्यान: एमुलेटर परिणाम और रियल फिजिकल फ़ोन परिणाम हमेशा अलग दिखाए जाते हैं।)*

1. Google Cloud Console में अपने Firebase प्रोजेक्ट के लिए एक नया **Least-Privilege Service Account** बनाएँ और केवल ये 2 अनुमतियाँ दें:
   - `roles/cloudtestservice.testAdmin`
   - Test Lab Results Bucket पर `roles/storage.objectAdmin`
2. उस Service Account की JSON Key डाउनलोड करें (कभी भी Git या चैट में न डालें)।
3. अपने GitHub Repository की **Settings → Secrets and variables → Actions → New repository secret** में जाएँ:
   - Name: `GCP_SA_KEY`
   - Secret: JSON Key की सामग्री पेस्ट करें।
4. GitHub **Actions → Phase 57 Supreme Autonomous Cloud Android Lab → Run workflow** में `run_firebase_test_lab_free_tier = true` चुनें।
5. यह Spark Free Quota (5 रियल फिजिकल फ़ोन रन/दिन, ₹0.00) पर असली Google Pixel फ़ोन में APK चलाकर वीडियो, लॉग्स और लाइव Google Sign-In / Firestore सत्यापन रिपोर्ट देगा।
