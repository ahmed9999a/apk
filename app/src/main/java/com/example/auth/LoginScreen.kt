package com.example.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess

@Composable
fun LoginScreen(
  viewModel: AuthViewModel,
  sessionExpiredNotice: Boolean,
  onLoginSuccess: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val focusManager = LocalFocusManager.current
  var passwordVisible by remember { mutableStateOf(false) }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors =
              listOf(
                BrandPrimary.copy(alpha = 0.14f),
                MaterialTheme.colorScheme.background,
                BrandSecondary.copy(alpha = 0.08f),
              )
          )
        )
        .safeDrawingPadding()
        .imePadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 460.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.size(76.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(BrandPrimary, BrandSecondary))),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Apartment,
          contentDescription = "شعار نظام إدارة الإيجارات",
          tint = Color.White,
          modifier = Modifier.size(40.dp),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = "نظام إدارة المستأجرين",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "إدارة الإيجارات والخصومات والتقارير المالية",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(20.dp))

      if (sessionExpiredNotice) {
        Surface(
          modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
          shape = RoundedCornerShape(12.dp),
          color = SemanticDanger.copy(alpha = 0.12f),
        ) {
          Text(
            text = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً لاستئناف المزامنة. بياناتك المحلية محفوظة.",
            style = MaterialTheme.typography.bodyMedium,
            color = SemanticDanger,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = uiState.mode == AuthMode.LOGIN,
              onClick = { viewModel.setMode(AuthMode.LOGIN) },
              label = { Text("تسجيل الدخول", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = BrandPrimary.copy(alpha = 0.16f),
                  selectedLabelColor = BrandPrimary,
                ),
              modifier = Modifier.weight(1f).testTag("auth_mode_login"),
            )
            FilterChip(
              selected = uiState.mode == AuthMode.SIGN_UP,
              onClick = { viewModel.setMode(AuthMode.SIGN_UP) },
              label = { Text("إنشاء حساب", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = BrandSecondary.copy(alpha = 0.16f),
                  selectedLabelColor = BrandSecondary,
                ),
              modifier = Modifier.weight(1f).testTag("auth_mode_signup"),
            )
          }

          OutlinedTextField(
            value = uiState.username,
            onValueChange = viewModel::onUsernameChange,
            label = { Text("اسم المستخدم") },
            supportingText =
              if (uiState.mode == AuthMode.SIGN_UP) {
                { Text("من 5 إلى 11 حرفاً") }
              } else null,
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
            singleLine = true,
            enabled = !uiState.isLoading,
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
              ),
            keyboardActions =
              KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("username_input"),
          )

          OutlinedTextField(
            value = uiState.password,
            onValueChange = viewModel::onPasswordChange,
            label = { Text("كلمة المرور") },
            supportingText =
              if (uiState.mode == AuthMode.SIGN_UP) {
                { Text("8 أحرف على الأقل") }
              } else null,
            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
            trailingIcon = {
              IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                  imageVector =
                    if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = if (passwordVisible) "إخفاء كلمة المرور" else "إظهار كلمة المرور",
                )
              }
            },
            visualTransformation =
              if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            enabled = !uiState.isLoading,
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
              ),
            keyboardActions =
              KeyboardActions(
                onDone = {
                  focusManager.clearFocus()
                  viewModel.submit(onLoginSuccess)
                }
              ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("password_input"),
          )

          if (!uiState.successMessage.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = SemanticSuccess.copy(alpha = 0.12f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = uiState.successMessage!!,
                style = MaterialTheme.typography.bodyMedium,
                color = SemanticSuccess,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          if (!uiState.errorMessage.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = SemanticDanger.copy(alpha = 0.1f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = uiState.errorMessage!!,
                style = MaterialTheme.typography.bodyMedium,
                color = SemanticDanger,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          Button(
            onClick = {
              focusManager.clearFocus()
              viewModel.submit(onLoginSuccess)
            },
            enabled = !uiState.isLoading,
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor =
                  if (uiState.mode == AuthMode.LOGIN) BrandPrimary else BrandSecondary,
                contentColor = Color.White,
              ),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("login_button"),
          ) {
            if (uiState.isLoading) {
              CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp),
              )
            } else {
              Text(
                text = if (uiState.mode == AuthMode.LOGIN) "تسجيل الدخول" else "إنشاء حساب",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          TextButton(
            onClick = {
              viewModel.setMode(
                if (uiState.mode == AuthMode.LOGIN) AuthMode.SIGN_UP else AuthMode.LOGIN
              )
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text =
                if (uiState.mode == AuthMode.LOGIN) "ليس لديك حساب؟ إنشاء حساب جديد"
                else "لديك حساب بالفعل؟ تسجيل الدخول",
              color = BrandPrimary,
            )
          }
        }
      }
    }
  }
}
