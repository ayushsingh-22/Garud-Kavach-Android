package com.garudkavach.shared.finance.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.model.*
import com.garudkavach.shared.finance.data.FinanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FinanceOverviewState(val month: String = YearMonth.now().toString(), val data: FinanceOverview? = null, val loading: Boolean = true, val error: String? = null)
@HiltViewModel class FinanceOverviewViewModel @Inject constructor(private val repo: FinanceRepository) : ViewModel() {
    private val _state=MutableStateFlow(FinanceOverviewState()); val state=_state.asStateFlow(); init{load()}
    fun setMonth(v:String){if(runCatching{YearMonth.parse(v)}.isSuccess){_state.update{it.copy(month=v)};load()}}
    fun retry()=load()
    private fun load()=viewModelScope.launch{_state.update{it.copy(loading=true,error=null)};when(val r=repo.overview(_state.value.month)){is AppResult.Success->_state.update{it.copy(data=r.data,loading=false)};is AppResult.Error->_state.update{it.copy(loading=false,error=r.error.toUserMessage())};AppResult.Loading->Unit}}
}

data class InvoiceState(val items:List<Invoice> = emptyList(),val filter:String="all",val selected:Invoice?=null,val loading:Boolean=true,val mutating:Boolean=false,val error:String?=null,val notice:String?=null)
@HiltViewModel class InvoiceViewModel @Inject constructor(private val repo:FinanceRepository):ViewModel(){
    private val _state=MutableStateFlow(InvoiceState());val state=_state.asStateFlow();init{load()}
    fun setFilter(v:String){_state.update{it.copy(filter=v)};load()};fun retry()=load();fun dismissNotice()=_state.update{it.copy(notice=null)};fun dismissDetail()=_state.update{it.copy(selected=null)}
    fun select(id:Int)=viewModelScope.launch{when(val r=repo.invoice(id)){is AppResult.Success->_state.update{it.copy(selected=r.data)};is AppResult.Error->_state.update{it.copy(notice=r.error.toUserMessage())};AppResult.Loading->Unit}}
    fun update(status:String){val id=_state.value.selected?.id?:return;viewModelScope.launch{_state.update{it.copy(mutating=true)};when(val r=repo.updateInvoice(id,status)){is AppResult.Success->{_state.update{it.copy(items=it.items.map{x->if(x.id==id)x.copy(status=status)else x},selected=it.selected?.copy(status=status),mutating=false,notice="Invoice marked $status.")}};is AppResult.Error->_state.update{it.copy(mutating=false,notice=r.error.toUserMessage())};AppResult.Loading->Unit}}}
    private fun load()=viewModelScope.launch{val showLoading=_state.value.items.isEmpty();if(showLoading)_state.update{it.copy(loading=true,error=null)};val f=_state.value.filter.takeUnless{it=="all"};when(val r=repo.invoices(f)){is AppResult.Success->_state.update{it.copy(items=r.data,loading=false,error=null)};is AppResult.Error->_state.update{cur->val m=r.error.toUserMessage();if(cur.items.isEmpty())cur.copy(loading=false,error=m) else cur.copy(loading=false,notice=m)};AppResult.Loading->Unit}}
}

data class ExpenseDraft(val category:String="",val description:String="",val amount:String="",val date:String=LocalDate.now().toString())
internal fun validateExpense(d:ExpenseDraft,today:LocalDate=LocalDate.now()):String?{val a=d.amount.toDoubleOrNull()?:return "Enter a valid amount.";if(a<=0)return "Amount must be greater than zero.";if(d.category.length>200)return "Category is too long.";if(d.description.length>1000)return "Description is too long.";val date=runCatching{LocalDate.parse(d.date)}.getOrNull()?:return "Use date format YYYY-MM-DD.";if(date.isAfter(today))return "Expense date cannot be in the future.";return null}
data class ExpenseState(val items:List<Expense> = emptyList(),val selected:Expense?=null,val editor:Boolean=false,val loading:Boolean=true,val saving:Boolean=false,val error:String?=null,val notice:String?=null)
@HiltViewModel class ExpenseViewModel @Inject constructor(private val repo:FinanceRepository):ViewModel(){
    private val _state=MutableStateFlow(ExpenseState());val state=_state.asStateFlow();init{load()};fun retry()=load();fun open()=_state.update{it.copy(editor=true)};fun close(){if(!_state.value.saving)_state.update{it.copy(editor=false)}};fun dismissDetail()=_state.update{it.copy(selected=null)};fun dismissNotice()=_state.update{it.copy(notice=null)}
    fun select(id:Int)=viewModelScope.launch{when(val r=repo.expense(id)){is AppResult.Success->_state.update{it.copy(selected=r.data)};is AppResult.Error->_state.update{it.copy(notice=r.error.toUserMessage())};AppResult.Loading->Unit}}
    fun save(d:ExpenseDraft){validateExpense(d)?.let{m->_state.update{it.copy(notice=m)};return};viewModelScope.launch{_state.update{it.copy(saving=true)};when(val r=repo.createExpense(ExpenseRequest(d.category.trim().ifBlank{null},d.description.trim().ifBlank{null},d.amount.toDouble(),d.date))){is AppResult.Success->_state.update{it.copy(items=listOf(r.data)+it.items,editor=false,saving=false,notice="Expense added.")};is AppResult.Error->_state.update{it.copy(saving=false,notice=r.error.toUserMessage())};AppResult.Loading->Unit}}}
    private fun load()=viewModelScope.launch{val showLoading=_state.value.items.isEmpty();if(showLoading)_state.update{it.copy(loading=true,error=null)};when(val r=repo.expenses()){is AppResult.Success->_state.update{it.copy(items=r.data,loading=false,error=null)};is AppResult.Error->_state.update{cur->val m=r.error.toUserMessage();if(cur.items.isEmpty())cur.copy(loading=false,error=m) else cur.copy(loading=false,notice=m)};AppResult.Loading->Unit}}
}

data class FinancePayrollState(val month:String=YearMonth.now().toString(),val items:List<Payroll> = emptyList(),val selected:Payroll?=null,val loading:Boolean=true,val mutating:Boolean=false,val error:String?=null,val notice:String?=null)
@HiltViewModel class FinancePayrollViewModel @Inject constructor(private val repo:FinanceRepository):ViewModel(){
    private val _state=MutableStateFlow(FinancePayrollState());val state=_state.asStateFlow();init{load()};fun retry()=load();fun setMonth(v:String){if(runCatching{YearMonth.parse(v)}.isSuccess){_state.update{it.copy(month=v)};load()}};fun dismissDetail()=_state.update{it.copy(selected=null)};fun dismissNotice()=_state.update{it.copy(notice=null)}
    fun select(id:Int)=viewModelScope.launch{when(val r=repo.payrollDetail(id)){is AppResult.Success->_state.update{it.copy(selected=r.data)};is AppResult.Error->_state.update{it.copy(notice=r.error.toUserMessage())};AppResult.Loading->Unit}}
    fun update(status:String){val id=_state.value.selected?.id?:return;viewModelScope.launch{_state.update{it.copy(mutating=true)};when(val r=repo.updatePayroll(id,status)){is AppResult.Success->_state.update{it.copy(items=it.items.map{x->if(x.id==id)x.copy(status=status)else x},selected=it.selected?.copy(status=status),mutating=false,notice="Payroll marked $status.")};is AppResult.Error->_state.update{it.copy(mutating=false,notice=r.error.toUserMessage())};AppResult.Loading->Unit}}}
    private fun load()=viewModelScope.launch{val showLoading=_state.value.items.isEmpty();if(showLoading)_state.update{it.copy(loading=true,error=null)};when(val r=repo.payroll(_state.value.month)){is AppResult.Success->_state.update{it.copy(items=r.data,loading=false,error=null)};is AppResult.Error->_state.update{cur->val m=r.error.toUserMessage();if(cur.items.isEmpty())cur.copy(loading=false,error=m) else cur.copy(loading=false,notice=m)};AppResult.Loading->Unit}}
}
