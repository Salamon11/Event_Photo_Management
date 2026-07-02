import { Component, TemplateRef, ViewChild, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../../core/services/auth.service';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Router, ActivatedRoute } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatDialogModule
  ],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  showAdminLogin = false;
  showAdminRegistration = false;
  guestOnly = false;
  adminOnly= false;

  adminLoginForm: FormGroup;
  adminRegisterForm: FormGroup;

  @ViewChild('adminRegistrationDialog') adminRegistrationDialog!: TemplateRef<any>;

  constructor(
    private authService: AuthService,
    private fb: FormBuilder,
    private router: Router,
    private route: ActivatedRoute,
    private snackBar: MatSnackBar,
    private dialog: MatDialog
  ) {
    this.adminLoginForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(8)]]
    });

    this.adminRegisterForm = this.fb.group({
      name: ['', [Validators.required, Validators.minLength(2)]],
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(8)]]
    });
  }

  ngOnInit(): void {
    // Check if this is a guest-only logout redirect
    this.route.queryParams.subscribe(params => {
      if (params['guestOnly'] === 'true') {
        this.guestOnly = true;
        this.showAdminLogin = false;
      }
      else {
        this.adminOnly = true;
        this.showAdminLogin = false;
      }
    });
  }

  loginWithGoogle(): void {
    this.authService.redirectToGoogleLogin();
  }

  openAdminRegistrationDialog(): void {
    this.dialog.open(this.adminRegistrationDialog, {
      width: '400px',
      disableClose: false
    });
  }

  onAdminLogin(): void {
    if (this.adminLoginForm.invalid) return;

    const { email, password } = this.adminLoginForm.value;
    this.authService.loginAdmin(email, password).subscribe({
      next: () => {
        this.snackBar.open('Admin login successful!', 'Close', { duration: 3000 });
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        console.error('Admin login failed:', err);
        this.snackBar.open('Admin login failed. Please check your credentials.', 'Close', { duration: 5000 });
      }
    });
  }

  onAdminRegister(): void {
    if (this.adminRegisterForm.invalid) return;

    const { name, email, password } = this.adminRegisterForm.value;
    this.authService.registerAdmin(name, email, password).subscribe({
      next: () => {
        this.snackBar.open('Admin registration successful!', 'Close', { duration: 3000 });
        this.dialog.closeAll();
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        console.error('Admin registration failed:', err);
        this.snackBar.open('Admin registration failed. Please try again.', 'Close', { duration: 5000 });
      }
    });
  }
}
