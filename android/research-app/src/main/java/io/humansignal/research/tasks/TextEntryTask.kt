package io.humansignal.research.tasks

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.InputType
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.FrameLayout
import io.humansignal.research.Marks
import io.humansignal.research.R
import io.humansignal.research.Task
import io.humansignal.research.add
import io.humansignal.research.button
import io.humansignal.research.column
import io.humansignal.research.input
import io.humansignal.research.label
import io.humansignal.research.row
import io.humansignal.research.scroll
import io.humansignal.sdk.HumanSignal

/**
 * T5 Metin yazma: sistem klavyesiyle sahte IBAN, tutar ve açıklama (`trackTextField`); 3 deneme.
 * SDK yalnızca zamanlama/uzunluk kaydeder; doğruluk kontrolü uygulamada yapılır, içerik hiçbir yere yazılmaz.
 *
 * Denemelerin ilk yarısında (`trial <= trials / 2`) IBAN'ın yanında "Kopyala" düğmesi çıkar ve IBAN alanında
 * bağlam menüsünden yapıştırmaya izin verilir; diğer denemelerde yapıştır menü seçeneği kaldırılır.
 * Kopyalama ve yapıştırma (ya da engellenen yapıştırma girişimi) `t5_copy` / `t5_paste` / `t5_paste_blocked`
 * marker'larıyla kaydedilir; pano içeriği kaydedilmez.
 */
class TextEntryTask : Task("t5", "text_entry", "Metin yazma", 3) {
    private val tracked = ArrayList<EditText>()

    override fun startTrial(trial: Int, container: FrameLayout) {
        cleanup()
        val r = host.random
        val iban = Fake.iban(r); val amount = Fake.amount(r); val desc = Fake.descriptions[r.nextInt(Fake.descriptions.size)]
        val pasteAllowed = trial <= trials / 2
        host.setInstruction("Aşağıdaki sahte bilgileri alanlara yazın.")
        val ctx = container.context
        val ibanIn = PasteAwareEditText(ctx, pasteAllowed) { allowed ->
            Marks.mark(if (allowed) "t5_paste" else "t5_paste_blocked", mapOf("task" to name, "trial" to trial.toString(), "field" to "iban"))
        }.apply {
            id = R.id.task_t5_iban
            contentDescription = "task_t5_iban"
            hint = "IBAN"
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        }
        val amountIn = ctx.input(R.id.task_t5_amount, "task_t5_amount", "Tutar", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val descIn = ctx.input(R.id.task_t5_desc, "task_t5_desc", "Açıklama")
        // Sayı klavyesi virgül göstermeyebilir: tutar alanı metin olarak da kabul edilir.
        amountIn.inputType = InputType.TYPE_CLASS_TEXT
        listOf(ibanIn to "iban", amountIn to "amount", descIn to "desc").forEach { (e, f) -> HumanSignal.trackTextField(e, f); tracked.add(e) }

        val ibanPrompt = ctx.label("IBAN: $iban").apply { id = R.id.task_t5_prompt_iban; contentDescription = "task_t5_prompt_iban" }
        val view = ctx.column(0) {
            if (pasteAllowed) {
                add(ctx.row {
                    add(ibanPrompt, 0, WRAP_CONTENT, 1f)
                    add(ctx.button(R.id.task_t5_copy_iban, "task_t5_copy_iban", "⧉ Kopyala") {
                        ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("IBAN", iban))
                        Marks.mark("t5_copy", mapOf("task" to name, "trial" to trial.toString(), "field" to "iban"))
                    }, WRAP_CONTENT, WRAP_CONTENT)
                })
            } else {
                add(ibanPrompt)
            }
            add(ibanIn)
            add(ctx.label("Tutar: $amount ₺").apply { id = R.id.task_t5_prompt_amount; contentDescription = "task_t5_prompt_amount" }); add(amountIn)
            add(ctx.label("Açıklama: $desc").apply { id = R.id.task_t5_prompt_desc; contentDescription = "task_t5_prompt_desc" }); add(descIn)
            add(ctx.button(R.id.task_t5_submit, "task_t5_submit", "Devam") {
                // Hangi alanın tutmadığı kaydedilir (içerik değil, yalnızca alan adı).
                val wrong = listOfNotNull(
                    "iban".takeIf { Fake.norm(ibanIn.text.toString()) != Fake.norm(iban) },
                    "amount".takeIf { Fake.norm(amountIn.text.toString()) != Fake.norm(amount) },
                    "desc".takeIf { Fake.norm(descIn.text.toString()) != Fake.norm(desc) },
                )
                host.trialEnded(if (wrong.isEmpty()) "ok" else "mismatch", if (wrong.isEmpty()) emptyMap() else mapOf("fields" to wrong.joinToString("+")))
            })
        }
        container.addView(ctx.scroll(view))
        view.post { host.trialStarted(mapOf("paste_allowed" to pasteAllowed.toString())) }
    }

    override fun cleanup() {
        tracked.forEach { HumanSignal.untrackTextField(it) }
        tracked.clear()
    }

    /**
     * Bağlam menüsündeki "Yapıştır"ı yakalar. İzin yoksa menüden kaldırılır ve yine de gelirse uygulanmaz.
     * Klavyenin kendi pano önerisinden yapılan yapıştırma buradan geçmez; SDK onu `text` satırında `paste` olarak işaretler.
     */
    private class PasteAwareEditText(
        ctx: Context,
        private val allowPaste: Boolean,
        private val onPaste: (allowed: Boolean) -> Unit,
    ) : EditText(ctx) {
        init {
            if (!allowPaste) {
                val stripPaste = object : ActionMode.Callback {
                    override fun onCreateActionMode(mode: ActionMode, menu: Menu) = true
                    override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
                        menu.removeItem(android.R.id.paste)
                        menu.removeItem(android.R.id.pasteAsPlainText)
                        return true
                    }
                    override fun onActionItemClicked(mode: ActionMode, item: MenuItem) = false
                    override fun onDestroyActionMode(mode: ActionMode) {}
                }
                customSelectionActionModeCallback = stripPaste
                customInsertionActionModeCallback = stripPaste
            }
        }

        override fun onTextContextMenuItem(id: Int): Boolean {
            if (id == android.R.id.paste || id == android.R.id.pasteAsPlainText) {
                onPaste(allowPaste)
                if (!allowPaste) return true
            }
            return super.onTextContextMenuItem(id)
        }
    }
}
