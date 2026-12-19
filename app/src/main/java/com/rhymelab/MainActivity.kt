package com.rhymelab
import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.View
import android.widget.*
import android.text.TextWatcher
import android.text.Editable
import android.content.Intent
import java.util.concurrent.Executors

class MainActivity:Activity(){
 private val green=0xff1ed760.toInt();private val bg=0xff121212.toInt();private val panel=0xff242424.toInt()
 private lateinit var root:LinearLayout;private lateinit var body:LinearLayout
 private val executor=Executors.newSingleThreadExecutor();private var metroBpm=90;private var metroBeats=4;private var metroDivision=1;private var dict:List<Entry> = emptyList();private var ready=false; private var initError:String?=null; private var pending:java.util.concurrent.Future<*>?=null; private var lookupIndex:Map<String,List<Entry>> = emptyMap(); private var byLanguage:Map<String,List<Entry>> = emptyMap()
 private var lex:Lexicon?=null; private var synonymLexicon:SynonymLexicon?=null;private var slangLexicon:SlangLexicon?=null;private var dictionaryMode=false; private var queryText=""; private var lang="ru";private var ui="ru";private var screen=0;private var request=0
 private val prefs by lazy{getSharedPreferences("rhymelab",MODE_PRIVATE)}
 private val tapTone by lazy{android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,80)}
 private fun tr(ru:String,uk:String,en:String)=when(ui){"uk"->uk;"en"->en;else->ru}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);metroBpm=prefs.getInt("metroBpm",90).coerceIn(40,240);ui=prefs.getString("ui","ru")?:"ru";projectId=prefs.getString("projectId","default")?:"default";show(0);executor.execute{try{lex=try{Lexicon(this)}catch(e:Exception){null};synonymLexicon=try{SynonymLexicon(this)}catch(e:Exception){null};slangLexicon=try{SlangLexicon(this)}catch(e:Exception){null};val list=mutableListOf<Entry>();for(l in listOf("ru","uk"))assets.open("$l.txt").bufferedReader().useLines{lines->lines.forEach{RhymeEngine.slavic(it,l)?.let(list::add)}};assets.open("en.tsv").bufferedReader().useLines{lines->lines.forEach{val p=it.split('\t');if(p.size==2)RhymeEngine.english(p[0],p[1])?.let(list::add)}};for(l in listOf("ru","uk","en")){assets.open("phrases_$l.txt").bufferedReader().useLines{lines->lines.forEach{line->val ws=line.split(' ');val es=ws.mapNotNull{w->list.firstOrNull{it.lang==l&&RhymeEngine.key(it.word)==RhymeEngine.key(w)}?:if(l=="en")null else RhymeEngine.slavic(w,l)};if(es.size==ws.size)RhymeEngine.phrase(es)?.let(list::add)}}};val index=list.groupBy{it.lang+":"+RhymeEngine.key(it.word)};val languages=list.groupBy{it.lang};runOnUiThread{dict=list;lookupIndex=index;byLanguage=languages;ready=true;if(screen==0)show(0)}}catch(ex:Exception){runOnUiThread{initError=ex.message?:"Dictionary initialization error";if(screen==0)show(0)}}}}
 private fun dp(n:Int)=(n*resources.displayMetrics.density+0.5f).toInt()
 private fun shape(color:Int,r:Int=14)=android.graphics.drawable.GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat()}
 private fun label(s:String,size:Float=16f,c:Int=Color.WHITE)=TextView(this).apply{text=s;textSize=size;setTextColor(c);setPadding(dp(4),dp(8),dp(4),dp(8))}
 private fun button(s:String,action:()->Unit)=Button(this).apply{text=s;isAllCaps=false;textSize=14f;setTextColor(Color.WHITE);background=shape(panel);minHeight=dp(44);minimumHeight=dp(44);setPadding(dp(8),dp(5),dp(8),dp(5));setOnClickListener{action()}}
 private fun vertical()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 private fun horizontal()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
 private fun field(h:String,value:String="")=EditText(this).apply{hint=h;setText(value);setTextColor(Color.WHITE);setHintTextColor(0xffaaaaaa.toInt());background=shape(panel);setPadding(dp(14),dp(12),dp(14),dp(12));textSize=17f}
 private fun spinner(items:List<String>,cb:(Int)->Unit)=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,items);onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:android.widget.AdapterView<*>?){};override fun onItemSelected(p:android.widget.AdapterView<*>?,v:View?,position:Int,id:Long){cb(position)}}}
 private fun gap(parent:LinearLayout,n:Int=8){parent.addView(View(this),LinearLayout.LayoutParams(1,dp(n)))}
 private fun show(which:Int){screen=which;request++;pending?.cancel(true);root=vertical();root.setBackgroundColor(bg);setContentView(root);root.setOnApplyWindowInsetsListener{v,i->if(android.os.Build.VERSION.SDK_INT>=30){val bars=i.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout() or android.view.WindowInsets.Type.ime());v.setPadding(bars.left+dp(16),bars.top+dp(8),bars.right+dp(16),bars.bottom+dp(8))}else{v.setPadding(i.systemWindowInsetLeft+dp(16),i.systemWindowInsetTop+dp(8),i.systemWindowInsetRight+dp(16),i.systemWindowInsetBottom+dp(8))};i};root.requestApplyInsets();val head=horizontal();head.addView(label("RhymeLab",26f,green),LinearLayout.LayoutParams(0,-2,1f));head.addView(button("⚙"){show(5)},LinearLayout.LayoutParams(dp(48),dp(44)));root.addView(head);gap(root);val scroll=ScrollView(this);body=vertical();scroll.addView(body);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));gap(root);val nav=horizontal();listOf(tr("Словарь","Словник","Dictionary"),tr("Синонимы","Синоніми","Synonyms"),tr("Студия","Студія","Studio"),tr("Темп","Темп","Tempo")).forEachIndexed{i,t->val b=button(t){show(i)};b.textSize=11f;b.isSingleLine=true;b.maxLines=1;b.ellipsize=android.text.TextUtils.TruncateAt.END;b.minWidth=0;b.minimumWidth=0;b.setPadding(dp(1),dp(4),dp(1),dp(4));b.setTextColor(if(i==which)green else Color.WHITE);nav.addView(b,LinearLayout.LayoutParams(0,dp(48),1f).apply{marginEnd=dp(2)})};root.addView(nav);when(which){0->rhymes();1->synonyms();2->studio();3->tempo();5->settings()}}
 private var typeIndex=0;private var cross=false;private var syllables=0;private var minScore=0;private var maxScore=100
 private fun rhymes(){
  val modes=horizontal()
  modes.addView(button(tr("Рифмы","Рими","Rhymes")){dictionaryMode=false;show(0)},LinearLayout.LayoutParams(0,dp(44),1f).apply{marginEnd=dp(4)})
  modes.addView(button(tr("Англицизмы и сленг","Англіцизми та сленг","Anglicisms & slang")){dictionaryMode=true;show(0)},LinearLayout.LayoutParams(0,dp(44),1f))
  body.addView(modes);gap(body,6)
  if(dictionaryMode){slang();return}
  val langs=listOf("ru","uk","en");val keys=listOf("all","exact","near","assonance","dissonance","rich","multi","compound","cross");val names=listOf(tr("Все","Усі","All"),tr("Точные","Точні","Exact"),tr("Неточные","Неточні","Near"),tr("Ассонанс","Асонанс","Assonance"),tr("Диссонанс","Дисонанс","Dissonance"),tr("Богатые","Багаті","Rich"),tr("Мультисложные","Багатоскладові","Multisyllabic"),tr("Составные","Складені","Compound"),tr("Межъязыковые","Міжмовні","Cross-language"))
  initError?.let{body.addView(label(it,14f,0xffff7777.toInt()))};body.addView(label(if(ready)tr("Найди свою рифму","Знайди свою риму","Find your rhyme") else tr("Загрузка словарей…","Завантаження словників…","Loading dictionaries…"),21f));if(ready&&lex?.available()!=true)body.addView(label(tr("Расширенная база недоступна: тестовый словарь","Розширена база недоступна: тестовий словник","Extended database unavailable: sample dictionary"),13f,0xffbbbbbb.toInt()));val query=field(tr("Введите слово","Введіть слово","Enter a word"),queryText);query.setSingleLine();body.addView(query);gap(body)
  val tools=horizontal();val ls=spinner(listOf("Русский","Українська","English")){lang=langs[it]};ls.setSelection(langs.indexOf(lang));tools.addView(ls,LinearLayout.LayoutParams(0,dp(48),1f));tools.addView(button(tr("Фильтры","Фільтри","Filters")){
   val box=vertical();box.setPadding(dp(16),dp(8),dp(16),dp(8));box.addView(spinner(names){typeIndex=it}.apply{setSelection(typeIndex)});box.addView(CheckBox(this).apply{text=tr("Все языки","Все языки","All languages");isChecked=cross;setOnCheckedChangeListener{_,v->cross=v}});box.addView(spinner(listOf(tr("Любое число слогов","Будь-яка кількість складів","Any syllables"),"1","2","3","4","5","6")){syllables=it}.apply{setSelection(syllables)});box.addView(spinner(listOf(tr("Любой процент","Будь-який відсоток","Any score"),tr("Ниже 60%","Нижче 60%","Below 60%"),tr("Ниже 70%","Нижче 70%","Below 70%"),tr("Ниже 80%","Нижче 80%","Below 80%"),tr("Ниже 90%","Нижче 90%","Below 90%"),tr("Ниже 100% · без точных","Нижче 100% · без точних","Below 100% · exclude exact"),tr("Только точные · 100%","Лише точні · 100%","Exact only · 100%"))){val bands=listOf(0 to 100,0 to 59,0 to 69,0 to 79,0 to 89,0 to 99,100 to 100);minScore=bands[it].first;maxScore=bands[it].second}.apply{setSelection(when{minScore==0&&maxScore==100->0;minScore==0&&maxScore==59->1;minScore==0&&maxScore==69->2;minScore==0&&maxScore==79->3;minScore==0&&maxScore==89->4;minScore==0&&maxScore==99->5;minScore==100&&maxScore==100->6;else->0})});android.app.AlertDialog.Builder(this).setTitle(tr("Фильтры","Фільтри","Filters")).setView(box).setPositiveButton("OK",null).show()
  },LinearLayout.LayoutParams(dp(110),dp(44)));body.addView(tools);gap(body)
  val choices=vertical();val results=vertical()
  fun runSearch(e:Entry){pending?.cancel(true);val token=++request;val t=keys[typeIndex];val c=cross;val m=minScore;val mx=maxScore;val sy=syllables;results.removeAllViews();results.addView(label(tr("Ищем рифмы…","Шукаємо рими…","Searching…")));val timeout=Runnable{if(token==request){request++;pending?.cancel(true);results.removeAllViews();results.addView(label(tr("Поиск превысил лимит времени. Попробуйте точные рифмы.","Пошук перевищив ліміт часу. Спробуйте точні рими.","Search timed out. Try exact rhymes.")))}};results.postDelayed(timeout,15000);pending=executor.submit{try{val extra=sequence{for(l in listOf("ru","uk"))if(c||t=="cross"||l==e.lang)lex?.let{yieldAll(it.candidates(e,l,t,sy))}};val local=if(c||t=="cross")dict.asSequence() else byLanguage[e.lang].orEmpty().asSequence();val hits=RhymeEngine.searchSequence(e,if(e.lang!="en"&&(c||t=="cross"))extra+local else local+extra,t,100,c,m,sy,System.nanoTime()+8_000_000_000L,maxScore=mx);runOnUiThread{if(token!=request)return@runOnUiThread;results.removeCallbacks(timeout);results.removeAllViews();results.addView(label(if(hits.isEmpty())tr("Нет совпадений","Немає збігів","No matches")else "${e.word} · ${hits.size}",19f,green));results.addView(label(tr("Быстрый поиск · выборка словаря","Швидкий пошук · вибірка словника","Fast search · dictionary shortlist"),12f,0xffbbbbbb.toInt()));hits.forEach{h->val card=vertical();card.background=shape(panel);card.setPadding(dp(10),dp(3),dp(10),dp(3));val r=horizontal();r.addView(label(h.entry.word,18f),LinearLayout.LayoutParams(0,-2,1f));r.addView(label("${h.score}%",15f,green));card.addView(r);card.addView(label(h.entry.lang.uppercase()+" · "+h.tags.joinToString(" / "){names[keys.indexOf(it)]},12f,0xffbbbbbb.toInt()));card.setOnClickListener{(getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("RhymeLab",h.entry.word));Toast.makeText(this,tr("Скопировано","Скопійовано","Copied"),Toast.LENGTH_SHORT).show()};results.addView(card);gap(results,6)}}}catch(ex:Exception){runOnUiThread{if(token==request){results.removeCallbacks(timeout);results.removeAllViews();results.addView(label(ex.message?:"Search error"))}}}}}
  fun select(){if(!ready){Toast.makeText(this,tr("Словари ещё загружаются","Словники ще завантажуються","Dictionaries loading"),Toast.LENGTH_SHORT).show();return};pending?.cancel(true);val q=query.text.toString().trim().lowercase();if(q.isEmpty())return;queryText=q;val l=lang;val token=++request;choices.removeAllViews();results.removeAllViews();results.addView(label(tr("Определяем произношение…","Визначаємо вимову…","Finding pronunciation…")));val lookupTimeout=Runnable{if(token==request){request++;pending?.cancel(true);results.removeAllViews();results.addView(label(tr("Не удалось определить произношение. Повторите поиск.","Не вдалося визначити вимову. Повторіть пошук.","Pronunciation lookup timed out. Retry.")))}};results.postDelayed(lookupTimeout,15000);pending=executor.submit{try{fun lookup(w:String):List<Entry> = (lookupIndex[l+":"+RhymeEngine.key(w)].orEmpty()+(if(l=="en") emptyList() else lex?.lookup(w,l)?:emptyList())).distinctBy{it.word to it.sounds}
  val known=if(q.contains(' '))listOfNotNull(RhymeEngine.phrase(q.split(Regex("\\s+")).mapNotNull{w->lookup(w).firstOrNull()?:RhymeEngine.slavic(w,l)}.takeIf{it.size==q.split(Regex("\\s+")).size}?:emptyList()))else lookup(q);val options=if(l=="en"||q.contains(' '))known else (known+RhymeEngine.stressOptions(q,l)).distinctBy{it.sounds to it.stress};runOnUiThread{if(token!=request)return@runOnUiThread;results.removeCallbacks(lookupTimeout);results.removeAllViews();if(options.isEmpty()){results.addView(label(tr("Слово не найдено","Слово не знайдено","Word not found")));return@runOnUiThread};if(options.size>1){choices.addView(label(tr("Выберите ударение / произношение","Виберіть наголос / вимову","Choose pronunciation"),14f));options.forEachIndexed{i,e->choices.addView(button((if(i<known.size)"★ " else "")+e.word+(if(l=="en")" · "+e.sounds.joinToString(" ") else "")){runSearch(e)});gap(choices,4)}};runSearch(options.first())}}catch(ex:Exception){runOnUiThread{if(token==request){results.removeCallbacks(lookupTimeout);results.removeAllViews();results.addView(label(ex.message?:"Lookup error"))}}}}}
  val go=button(tr("Найти рифмы","Знайти рими","Find rhymes")){select()};go.background=shape(green);go.setTextColor(bg);body.addView(go);gap(body);body.addView(choices);body.addView(results);query.setOnEditorActionListener{_,_,_->select();true};query.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){queryText=s.toString();request++;pending?.cancel(true);choices.removeAllViews();results.removeAllViews()};override fun afterTextChanged(s:Editable?){}})
 }

 private fun synonyms(){
  body.addView(label(tr("Русский словарь синонимов","Російський словник синонімів","Russian synonym dictionary"),21f,green))
  body.addView(label(tr("Отдельно от поиска рифм","Окремо від пошуку рим","Independent from rhyme search"),13f,0xffaaaaaa.toInt()))
  gap(body)
  val query=field(tr("Введите русское слово","Введіть російське слово","Enter a Russian word"))
  query.setSingleLine()
  body.addView(query)
  gap(body)
  val results=vertical()
  fun search(){
   val q=query.text.toString().trim()
   results.removeAllViews()
   if(q.isBlank())return
   val source=synonymLexicon
   if(source?.available()!=true){
    results.addView(label(tr("Словарь синонимов недоступен","Словник синонімів недоступний","Synonym dictionary unavailable"),14f,0xffff7777.toInt()))
    return
   }
   val progress=label(tr("Поиск…","Пошук…","Searching…"),14f,0xffaaaaaa.toInt())
   results.addView(progress)
   executor.execute{
    try{
     val found=source.search(q)
     runOnUiThread{
      results.removeAllViews()
      if(found.isEmpty()){
       results.addView(label(tr("Ничего не найдено","Нічого не знайдено","No results found"),15f))
      }else{
       results.addView(label(tr("Найдено значений: ","Знайдено значень: ","Meanings found: ")+found.size,14f,green))
       found.forEach{group->
        val card=vertical()
        card.background=shape(panel)
        card.setPadding(dp(12),dp(5),dp(12),dp(8))
        card.addView(label(group.name,19f,green))
        if(group.definition.isNotBlank())card.addView(label(group.definition,13f,0xffcccccc.toInt()))
        if(group.synonyms.isNotEmpty()){
         card.addView(label(tr("Синонимы","Синоніми","Synonyms"),14f,Color.WHITE))
         card.addView(label(group.synonyms.joinToString(" · "),15f))
        }
        if(group.similars.isNotEmpty()){
         card.addView(label(tr("Близкие по смыслу","Близькі за значенням","Related in meaning"),13f,0xffbbbbbb.toInt()))
         card.addView(label(group.similars.joinToString(" · "),14f,0xffbbbbbb.toInt()))
        }
        results.addView(card);gap(results,8)
       }
      }
     }
    }catch(e:Exception){
     runOnUiThread{results.removeAllViews();results.addView(label(e.message?:tr("Ошибка поиска","Помилка пошуку","Search error"),14f,0xffff7777.toInt()))}
    }
   }
  }
  val go=button(tr("Найти синонимы","Знайти синоніми","Find synonyms")){search()}
  go.background=shape(green);go.setTextColor(bg)
  body.addView(go);gap(body);body.addView(results)
  query.setOnEditorActionListener{_,_,_->search();true}
 }

 private fun slang(){
  body.addView(label(tr("Англицизмы и сленг","Англіцизми та сленг","Anglicisms & slang"),22f,green))
  body.addView(label(tr("Общий офлайн-словарь: значения, варианты и категории","Загальний офлайн-словник: значення, варіанти й категорії","Offline dictionary: meanings, variants and categories"),13f,0xffaaaaaa.toInt()))
  val source=slangLexicon ?: try{SlangLexicon(this).also{slangLexicon=it}}catch(e:Exception){null}
  body.addView(label(source?.let{tr("Записей: ${it.count()} · русский и английский","Записей: ${it.count()} · русский и английский","${it.count()} entries · Russian and English")}?:tr("Словарь недоступен","Словник недоступний","Lexicon unavailable"),12f,green))
  gap(body)
  val query=field(tr("Найти слово, вариант или значение","Найти слово, вариант или значение","Search word or meaning"))
  query.setSingleLine()
  body.addView(query);gap(body)
  val controls=horizontal()
  var language="all"
  var category="all"
  val langSpinner=spinner(listOf(tr("Все языки","Усі мови","All languages"),"Русский","English")){language=listOf("all","ru","en")[it]}
  controls.addView(langSpinner,LinearLayout.LayoutParams(0,dp(48),1f))
  val categorySpinner=spinner(listOf(tr("Все категории","Все категории","All categories"),"Music","Internet","Emotions","Lifestyle","Street","Creative")){category=listOf("all","music","internet","emotions","lifestyle","street","creative")[it]}
  controls.addView(categorySpinner,LinearLayout.LayoutParams(0,dp(48),1f))
  body.addView(controls);gap(body)
  val results=vertical()
  fun render(){
   results.removeAllViews()
   val lexicon=source
   if(lexicon==null){results.addView(label(tr("Не удалось загрузить словарь","Не удалось загрузить словарь","Could not load lexicon"),14f,0xffff7777.toInt()));return}
   val found=lexicon.search(query.text.toString(),language,category)
   results.addView(label(tr("Найдено: ${found.size}","Найдено: ${found.size}","Found: ${found.size}"),13f,green))
   if(found.isEmpty()){results.addView(label(tr("Попробуй другое слово или категорию","Попробуй другое слово или категорию","Try another word or category"),14f,0xffaaaaaa.toInt()));return}
   found.forEach{entry->
    val card=vertical()
    card.background=shape(panel)
    card.setPadding(dp(12),dp(5),dp(12),dp(8))
    val top=horizontal()
    top.addView(label(entry.word,19f,green),LinearLayout.LayoutParams(0,-2,1f))
    top.addView(label(entry.language.uppercase(),11f,0xffaaaaaa.toInt()))
    card.addView(top)
    card.addView(label(entry.meaning,14f))
    if(entry.variants.isNotEmpty())card.addView(label(tr("Варианты: ","Варіанти: ","Variants: ")+entry.variants.joinToString(" · "),12f,0xffbbbbbb.toInt()))
    card.addView(label("${entry.category.uppercase()} · ${entry.status} · ${entry.era}",11f,0xff999999.toInt()))
    card.setOnClickListener{(getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("RhymeLab",entry.word));Toast.makeText(this,tr("Слово скопировано","Слово скопировано","Word copied"),Toast.LENGTH_SHORT).show()}
    results.addView(card);gap(results,6)
   }
  }
  val go=button(tr("Найти","Найти","Search")){render()}
  go.background=shape(green);go.setTextColor(bg)
  body.addView(go);gap(body);body.addView(results)
  query.setOnEditorActionListener{_,_,_->render();true}
  render()
 }
 private val projects by lazy{try{org.json.JSONObject(prefs.getString("projects","{}")?:"{}") }catch(e:Exception){org.json.JSONObject()}}
 private var projectId="default"
 private fun storeProjects(){prefs.edit().putString("projects",projects.toString()).putString("projectId",projectId).apply()}
 private var player:android.media.MediaPlayer?=null;private var recorder:android.media.MediaRecorder?=null;private var recordingFile:java.io.File?=null;private var vocal:android.media.MediaPlayer?=null
 private fun audioError(e:Exception){Toast.makeText(this,e.message?:"Audio error",Toast.LENGTH_LONG).show()}
 private fun stopRecording(){val r=recorder?:return;recorder=null;try{r.stop()}catch(e:Exception){recordingFile?.delete();audioError(e)}finally{r.release()}}
 private fun startRecording(){if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),401);return};if(recorder!=null)return;try{val dir=java.io.File(filesDir,"recordings").apply{mkdirs()};val f=java.io.File(dir,"${projectId}-${System.currentTimeMillis()}.m4a");val r=if(android.os.Build.VERSION.SDK_INT>=31)android.media.MediaRecorder(this)else android.media.MediaRecorder();recorder=r;recordingFile=f;r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC);r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4);r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC);r.setAudioSamplingRate(44100);r.setAudioEncodingBitRate(128000);r.setOutputFile(f.absolutePath);r.prepare();r.start();Toast.makeText(this,tr("Запись началась","Запис розпочато","Recording started"),Toast.LENGTH_SHORT).show()}catch(e:Exception){recorder?.release();recorder=null;recordingFile?.delete();audioError(e)}}
 private fun audioPanel(){body.addView(label(tr("Аудиостудия","Аудіостудія","Audio studio"),20f,green));body.addView(button(tr("Импорт минусовки","Імпорт мінусовки","Import instrumental")){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="audio/*"},303)});gap(body);val bar=horizontal();bar.addView(button(tr("Играть / пауза","Грати / пауза","Play / pause")){try{val p=player;if(p==null)Toast.makeText(this,tr("Выберите аудиофайл","Виберіть аудіофайл","Choose audio file"),Toast.LENGTH_SHORT).show()else if(p.isPlaying)p.pause()else p.start()}catch(e:Exception){audioError(e)}},LinearLayout.LayoutParams(0,-2,1f));bar.addView(button(tr("С начала","З початку","Restart")){try{player?.seekTo(0)}catch(e:Exception){audioError(e)}},LinearLayout.LayoutParams(0,-2,1f));body.addView(bar);body.addView(CheckBox(this).apply{text=tr("Повтор минусовки","Повтор мінусовки","Loop instrumental");isChecked=player?.isLooping==true;setOnCheckedChangeListener{_,v->player?.isLooping=v}});val rec=horizontal();rec.addView(button(tr("● Запись","● Запис","● Record")){startRecording()},LinearLayout.LayoutParams(0,-2,1f));rec.addView(button(tr("■ Стоп","■ Стоп","■ Stop")){stopRecording()},LinearLayout.LayoutParams(0,-2,1f));body.addView(rec);body.addView(button(tr("Прослушать записи","Прослухати записи","Listen to recordings")){val fs=java.io.File(filesDir,"recordings").listFiles()?.filter{it.extension=="m4a"&&it.name.startsWith(projectId+"-") }?.sortedByDescending{it.lastModified()}.orEmpty();if(fs.isEmpty()){Toast.makeText(this,tr("Нет записей","Немає записів","No recordings"),Toast.LENGTH_SHORT).show()}else android.app.AlertDialog.Builder(this).setItems(fs.map{java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it.lastModified()))}.toTypedArray()){_,i->try{player?.pause();vocal?.release();vocal=android.media.MediaPlayer().apply{setDataSource(fs[i].absolutePath);prepare();start()}}catch(e:Exception){audioError(e)}}.setNegativeButton("OK",null).show()});body.addView(button(tr("Остановить прослушивание","Зупинити прослуховування","Stop playback")){vocal?.release();vocal=null});gap(body)}
 private fun studio(){
  if(projects.length()==0){projects.put("default",org.json.JSONObject().put("title",prefs.getString("title","")).put("lyrics",prefs.getString("lyrics","")));storeProjects()};if(!projects.has(projectId))projectId=projects.keys().next()
  body.addView(label(tr("Студия песен","Студія пісень","Song studio"),22f));val projectBar=horizontal();projectBar.addView(button(tr("Проекты","Проєкти","Projects")){val ids=projects.keys().asSequence().toList();val names=ids.map{projects.getJSONObject(it).optString("title").ifBlank{tr("Без названия","Без назви","Untitled")}};android.app.AlertDialog.Builder(this).setTitle(tr("Проекты","Проєкти","Projects")).setItems(names.toTypedArray()){_,i->projectId=ids[i];storeProjects();show(1)}.show()},LinearLayout.LayoutParams(0,-2,1f));projectBar.addView(button(tr("+ Новый","+ Новий","+ New")){projectId=java.util.UUID.randomUUID().toString();projects.put(projectId,org.json.JSONObject().put("title","").put("lyrics",""));storeProjects();show(1)},LinearLayout.LayoutParams(0,-2,1f));body.addView(projectBar);gap(body)
  val data=projects.getJSONObject(projectId);val title=field(tr("Название","Назва","Title"),data.optString("title"));body.addView(title);gap(body);val text=field(tr("Текст песни","Текст пісні","Lyrics"),data.optString("lyrics"));text.minLines=8;text.gravity=android.view.Gravity.TOP;body.addView(text);fun save(){data.put("title",title.text.toString()).put("lyrics",text.text.toString());storeProjects()};val analysis=label("",14f,0xffbbbbbb.toInt());body.addView(analysis)
  val helperBox=vertical().apply{background=shape(panel);setPadding(dp(10),dp(8),dp(10),dp(10));visibility=View.GONE}
  val helperResults=vertical()
  fun helperMessage(message:String){helperResults.removeAllViews();helperResults.addView(label(message,14f,0xffdddddd.toInt()))}
  fun showWriterAnalysis(){
   helperResults.removeAllViews()
   val report=WriterAssistant.analyze(text.text.toString())
   if(report.lines.isEmpty()){helperMessage(tr("Добавь несколько строк — и я проверю текст.","Додай кілька рядків — і я перевірю текст.","Add a few lines and I'll check the lyrics."));return}
   helperResults.addView(label(tr("Строки и слоги","Рядки та склади","Lines and syllables"),16f,green))
   report.lines.forEach{row->helperResults.addView(label("#${row.number} · ${row.syllables} ${tr("слогов","складів","syllables")} · …${row.ending}",13f))}
   if(report.syllableRange>2)helperResults.addView(label(tr("Ритм: заметная разница по длине строк (разброс ${report.syllableRange} слогов).","Ритм: помітна різниця в довжині рядків (розкид ${report.syllableRange} складів).","Rhythm: line lengths vary noticeably (range ${report.syllableRange} syllables)."),14f,0xffffc266.toInt()))
   else helperResults.addView(label(tr("Длина строк достаточно ровная по числу слогов.","Довжина рядків досить рівна за кількістю складів.","Line lengths are fairly even by syllable count."),13f,green))
   if(report.repeatedEndings.isNotEmpty()){helperResults.addView(label(tr("Повторяющиеся окончания:","Повторювані закінчення:","Repeated line endings:"),14f,0xffffc266.toInt()));report.repeatedEndings.forEach{(word,nums)->helperResults.addView(label("${word} · ${nums.joinToString(", ")}",13f))}}
   if(report.repeatedWords.isNotEmpty()){helperResults.addView(label(tr("Часто повторяются слова:","Часто повторюються слова:","Frequently repeated words:"),14f,0xffffc266.toInt()));helperResults.addView(label(report.repeatedWords.entries.joinToString(" · "){"${it.key} ×${it.value}"},13f))}
   if(report.repeatedPhrases.isNotEmpty()){helperResults.addView(label(tr("Повторяющиеся фрагменты:","Повторювані фрагменти:","Repeated phrases:"),14f,0xffffc266.toInt()));report.repeatedPhrases.entries.take(8).forEach{(phrase,nums)->helperResults.addView(label("«$phrase» · ${nums.joinToString(", ")}",13f))}}
   if(report.duplicateLines.isNotEmpty()){helperResults.addView(label(tr("Полностью повторяются строки:","Повністю повторюються рядки:","Duplicate lines:"),14f,0xffffc266.toInt()));report.duplicateLines.values.forEach{nums->helperResults.addView(label(nums.joinToString(", "),13f))}}
   if(report.repeatedEndings.isEmpty()&&report.repeatedWords.isEmpty()&&report.repeatedPhrases.isEmpty())helperResults.addView(label(tr("Явных повторов окончаний, слов и фраз не нашёл.","Явних повторів закінчень, слів і фраз не знайшов.","No obvious repeated endings, words or phrases found."),13f,green))
  }
  fun showCompoundRhymes(){
   helperResults.removeAllViews()
   val lastLine=text.text.toString().lines().lastOrNull{it.isNotBlank()&&!it.trim().startsWith("[")}?.trim().orEmpty()
   val words=Regex("[\\p{L}’'-]+").findAll(lastLine).map{it.value}.toList().takeLast(3)
   if(words.isEmpty()){helperMessage(tr("Сначала напиши строку в редакторе.","Спочатку напиши рядок у редакторі.","Write a line in the editor first."));return}
   val language=if(words.any{it.any{ch->ch in "іїєґІЇЄҐ"}})"uk" else if(words.any{it.any{ch->ch in "абвгдеёжзийклмнопрстуфхцчшщъыьэюя"}})"ru" else "en"
   fun findEntry(word:String):Entry?=lookupIndex[language+":"+RhymeEngine.key(word)].orEmpty().firstOrNull()?:if(language=="en")null else lex?.lookup(word,language)?.firstOrNull()?:RhymeEngine.slavic(word,language)
   val parts=words.mapNotNull(::findEntry)
   val query=if(parts.size==words.size&&parts.size>1)RhymeEngine.phrase(parts) else findEntry(words.last())
   if(query==null){helperMessage(tr("Не удалось определить произношение последнего слова. Попробуй другое окончание.","Не вдалося визначити вимову останнього слова. Спробуй інше закінчення.","Couldn't identify the last word's pronunciation. Try another ending."));return}
   helperResults.addView(label(tr("Составные рифмы к «${query.word}»","Складені рими до «${query.word}»","Phrase rhymes for “${query.word}”"),15f,green))
   val hits=if(parts.size in 2..3)RhymeEngine.searchCompoundPhrases(parts,byLanguage[language].orEmpty().asSequence(),limit=12,minScore=35,deadlineNanos=System.nanoTime()+2_000_000_000L)else RhymeEngine.searchSequence(query,byLanguage[language].orEmpty().asSequence(),type="compound",limit=12,minScore=35,deadlineNanos=System.nanoTime()+2_000_000_000L)
   if(hits.isEmpty()){helperResults.addView(label(tr("Пока нет подходящих словосочетаний. Попробуй поиск по одному последнему слову.","Поки немає відповідних словосполучень. Спробуй пошук за одним останнім словом.","No matching phrases yet. Try searching with just the final word."),13f));return}
   hits.forEach{hit->helperResults.addView(button("${hit.entry.word} · ${hit.score}%"){text.append(if(text.text.endsWith("\n"))hit.entry.word else "\n"+hit.entry.word);save()});gap(helperResults,3)}
  }
  fun showSlangPicks(){
   helperResults.removeAllViews()
   val source=slangLexicon?:try{SlangLexicon(this).also{slangLexicon=it}}catch(e:Exception){null}
   val lyrics=text.text.toString()
   val hasCyrillic=lyrics.any{it in 'а'..'я'||it in 'А'..'Я'||it=='ё'||it=='Ё'}
   val language=if(!hasCyrillic&&Regex("[a-zA-Z]").containsMatchIn(lyrics))"en" else "ru"
   val picked=source?.suggestFor(lyrics,language,16).orEmpty()
   helperResults.addView(label(tr("Подборка по содержанию текста — нажми, чтобы вставить","Добірка за змістом тексту — натисни, щоб вставити","Suggestions matched to your lyrics — tap to insert"),14f,green))
   if(picked.isEmpty()){helperMessage(tr("Подходящих слов пока нет. Добавь больше контекста в текст.","Поки немає відповідних слів. Додай більше контексту до тексту.","No matching words yet. Add more context to your lyrics."));return}
   picked.forEach{entry->helperResults.addView(button("${entry.word} — ${entry.meaning}"){text.append(if(text.text.endsWith("\n"))entry.word else " "+entry.word);save()});gap(helperResults,3)}
  }
  val helperToggle=button(tr("✦ Помощник автора","✦ Помічник автора","✦ Writing assistant")){helperBox.visibility=if(helperBox.visibility==View.VISIBLE)View.GONE else View.VISIBLE}
  body.addView(helperToggle);gap(body)
  val helperActions=vertical()
  helperActions.addView(button(tr("Проверить текст","Перевірити текст","Analyze lyrics")){showWriterAnalysis()});gap(helperActions,4)
  helperActions.addView(button(tr("Составные рифмы к последней строке","Складені рими до останнього рядка","Phrase rhymes for last line")){showCompoundRhymes()});gap(helperActions,4)
  helperActions.addView(button(tr("Подобрать сленг и англицизмы","Підібрати сленг та англіцизми","Suggest slang and English")){showSlangPicks()})
  helperBox.addView(helperActions);gap(helperBox);helperBox.addView(helperResults);body.addView(helperBox);gap(body)
  fun analyze(){val lines=text.text.toString().lines().filter{it.isNotBlank()&&!it.startsWith("[")};analysis.text=tr("Слоги по строкам: ","Склади за рядками: ","Syllables per line: ")+lines.map{line->if(line.any{it.lowercaseChar() in "аеёиоуыэюяіїє"})line.count{it.lowercaseChar() in "аеёиоуыэюяіїє"}.toString()else "—"}.joinToString(" · ")}
  val watcher=object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){save();analyze()};override fun afterTextChanged(s:Editable?){}};title.addTextChangedListener(watcher);text.addTextChangedListener(watcher);analyze()
  val sections=horizontal();listOf(tr("Куплет","Куплет","Verse"),tr("Припев","Приспів","Chorus"),tr("Бридж","Бридж","Bridge")).forEach{part->sections.addView(button(part){text.append("\n[$part]\n")},LinearLayout.LayoutParams(0,-2,1f))};body.addView(sections);gap(body)
  body.addView(button(tr("Экспорт текста","Експорт тексту","Export lyrics")){save();startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,title.text.toString()+"\n\n"+text.text.toString())},"RhymeLab"))});gap(body);body.addView(button(tr("Резервная копия проектов","Резервна копія проєктів","Backup projects")){save();startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="application/json";putExtra(Intent.EXTRA_TITLE,"RhymeLab-backup.json")},301)});gap(body);body.addView(button(tr("Восстановить копию","Відновити копію","Restore backup")){startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="application/json"},302)});gap(body);body.addView(button(tr("Метроном вкл/выкл","Метроном увімк/вимк","Toggle metronome")){if(MetronomeService.isRunning)stopMetronome()else startMetronome()});gap(body);audioPanel()
 }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(resultCode!=RESULT_OK)return;val uri=data?.data?:return;try{if(requestCode==303){player?.release();player=null;val p=android.media.MediaPlayer();player=p;p.setDataSource(this,uri);p.setOnPreparedListener{Toast.makeText(this,tr("Минусовка готова","Мінусовка готова","Instrumental ready"),Toast.LENGTH_SHORT).show()};p.setOnErrorListener{_,_,_->player?.release();player=null;Toast.makeText(this,"Audio error",Toast.LENGTH_LONG).show();true};p.prepareAsync();return};if(requestCode==301){contentResolver.openOutputStream(uri)?.use{it.write(projects.toString().toByteArray(Charsets.UTF_8))}}else if(requestCode==302){val raw=contentResolver.openInputStream(uri)?.bufferedReader()?.use{it.readText()}?:return;val imported=org.json.JSONObject(raw);val ids=imported.keys().asSequence().toList();val clean=ids.map{val p=imported.getJSONObject(it);org.json.JSONObject().put("title",p.getString("title")).put("lyrics",p.getString("lyrics"))};clean.forEach{projects.put(java.util.UUID.randomUUID().toString(),it)};storeProjects();show(1)}else return;Toast.makeText(this,"OK",Toast.LENGTH_SHORT).show()}catch(e:Exception){Toast.makeText(this,e.message?:"Error",Toast.LENGTH_LONG).show()}}
 private fun sendMetronomeUpdate() {
  if (MetronomeService.isRunning) {
   val intent = Intent(this, MetronomeService::class.java).apply {
    action = MetronomeService.ACTION_UPDATE
    putExtra(MetronomeService.EXTRA_BPM, metroBpm)
    putExtra(MetronomeService.EXTRA_BEATS, metroBeats)
    putExtra(MetronomeService.EXTRA_DIVISION, metroDivision)
   }
   startService(intent)
  }
 }
 private fun startMetronome() {
  if (android.os.Build.VERSION.SDK_INT >= 33 &&
   checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
   requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 701)
   return
  }
  val intent = Intent(this, MetronomeService::class.java).apply {
   action = MetronomeService.ACTION_START
   putExtra(MetronomeService.EXTRA_BPM, metroBpm)
   putExtra(MetronomeService.EXTRA_BEATS, metroBeats)
   putExtra(MetronomeService.EXTRA_DIVISION, metroDivision)
  }
  if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
 }
 private fun stopMetronome() {
  startService(Intent(this, MetronomeService::class.java).setAction(MetronomeService.ACTION_STOP))
 }
 override fun onRequestPermissionsResult(requestCode:Int, permissions:Array<out String>, grantResults:IntArray) {
  super.onRequestPermissionsResult(requestCode, permissions, grantResults)
  if (requestCode == 701 && grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) startMetronome()
 }
 private fun tempo() {
  val value = label("$metroBpm BPM", 32f, green).apply { gravity = android.view.Gravity.CENTER }
  body.addView(value, LinearLayout.LayoutParams(-1, -2))
  gap(body, 4)
  lateinit var seek: SeekBar
  val stepper = horizontal()
  stepper.addView(button("−") {
   metroBpm = (metroBpm - 1).coerceIn(40, 240)
   prefs.edit().putInt("metroBpm", metroBpm).apply()
   value.text = "$metroBpm BPM"
   seek.progress = metroBpm - 40
   sendMetronomeUpdate()
  }, LinearLayout.LayoutParams(dp(58), dp(52)))
  seek = SeekBar(this).apply {
   max = 200
   progress = metroBpm - 40
   progressDrawable = android.graphics.drawable.LayerDrawable(arrayOf(
    android.graphics.drawable.GradientDrawable().apply {
     setColor(0xff3a3a3a.toInt()); cornerRadius = dp(20).toFloat()
    },
    android.graphics.drawable.ClipDrawable(
     android.graphics.drawable.GradientDrawable().apply {
      setColor(green); cornerRadius = dp(20).toFloat()
     }, android.view.Gravity.LEFT, android.graphics.drawable.ClipDrawable.HORIZONTAL
    )
   )).apply {
    setId(0, android.R.id.background)
    setId(1, android.R.id.progress)
   }
   thumb = android.graphics.drawable.GradientDrawable().apply {
    shape = android.graphics.drawable.GradientDrawable.OVAL
    setColor(green); setSize(dp(22), dp(22))
   }
   progressTintList = android.content.res.ColorStateList.valueOf(green)
   thumbTintList = null
   setPadding(dp(8), 0, dp(8), 0)
   minimumHeight = dp(38)
   setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
    override fun onStartTrackingTouch(s: SeekBar?) {}
    override fun onStopTrackingTouch(s: SeekBar?) {}
    override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) {
     metroBpm = p + 40
     value.text = "$metroBpm BPM"
     if (user) {
      prefs.edit().putInt("metroBpm", metroBpm).apply()
      sendMetronomeUpdate()
     }
    }
   })
  }
  stepper.addView(seek, LinearLayout.LayoutParams(0, dp(52), 1f))
  stepper.addView(button("+") {
   metroBpm = (metroBpm + 1).coerceIn(40, 240)
   prefs.edit().putInt("metroBpm", metroBpm).apply()
   value.text = "$metroBpm BPM"
   seek.progress = metroBpm - 40
   sendMetronomeUpdate()
  }, LinearLayout.LayoutParams(dp(58), dp(52)))
  body.addView(stepper)
  gap(body, 12)
  body.addView(label(tr("Размер такта", "Розмір такту", "Time signature"), 13f, 0xffaaaaaa.toInt()))
  body.addView(spinner(listOf("2/4", "3/4", "4/4", "5/4", "7/4")) {
   metroBeats = listOf(2, 3, 4, 5, 7)[it]
   sendMetronomeUpdate()
  }.apply { setSelection(listOf(2, 3, 4, 5, 7).indexOf(metroBeats).coerceAtLeast(0)) },
   LinearLayout.LayoutParams(-1, dp(50)))
  gap(body, 6)
  body.addView(label(tr("Деление", "Поділ", "Subdivision"), 13f, 0xffaaaaaa.toInt()))
  body.addView(spinner(listOf("1/4", "1/8", "1/16", "Triplets")) {
   metroDivision = listOf(1, 2, 4, 3)[it]
   sendMetronomeUpdate()
  }.apply { setSelection(listOf(1, 2, 4, 3).indexOf(metroDivision).coerceAtLeast(0)) },
   LinearLayout.LayoutParams(-1, dp(50)))
  gap(body, 10)
  body.addView(button(if (MetronomeService.isRunning) tr("Остановить", "Зупинити", "Stop") else tr("Запустить метроном", "Запустити метроном", "Start metronome")) {
   if (MetronomeService.isRunning) stopMetronome() else startMetronome()
   show(3)
  }.apply { background = shape(green); setTextColor(bg) }, LinearLayout.LayoutParams(-1, dp(50)))
  gap(body, 6)
  var last = 0L
  val intervals = mutableListOf<Long>()
  body.addView(button(tr("Tap tempo", "Tap tempo", "Tap tempo")) {
   // Give immediate audible feedback for each tap without starting the metronome.
   tapTone.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 45)
   val now = android.os.SystemClock.elapsedRealtime()
   if (last > 0) {
    val delta = now - last
    if (delta in 250..1500) {
     intervals.add(delta)
     if (intervals.size > 5) intervals.removeAt(0)
     metroBpm = (60000 / intervals.average()).toInt().coerceIn(40, 240)
     prefs.edit().putInt("metroBpm", metroBpm).apply()
     value.text = "$metroBpm BPM"
     seek.progress = metroBpm - 40
     if (MetronomeService.isRunning) sendMetronomeUpdate()
    } else intervals.clear()
   }
   last = now
  }, LinearLayout.LayoutParams(-1, dp(48)))
 }
 private fun settings(){body.addView(label(tr("Язык интерфейса","Мова інтерфейсу","Interface language")));listOf("ru" to "Русский","uk" to "Українська","en" to "English").forEach{(k,n)->body.addView(button(n){ui=k;prefs.edit().putString("ui",k).apply();show(3)})}}
 override fun onStop(){super.onStop();stopRecording();try{player?.pause();vocal?.pause()}catch(_:Exception){}}
 override fun onDestroy(){pending?.cancel(true);executor.shutdownNow();player?.release();vocal?.release();tapTone.release();super.onDestroy()}
}
