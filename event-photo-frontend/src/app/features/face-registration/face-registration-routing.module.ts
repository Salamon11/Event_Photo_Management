import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { FaceRegistrationComponent } from './';
import { RegistrationSuccessComponent } from './registration-success/registration-success.component';

const routes: Routes = [
  {
    path: '',
    component: FaceRegistrationComponent,
    title: 'Face Registration'
  },
  {
    path: 'success',
    component: RegistrationSuccessComponent,
    title: 'Registration Successful'
  }
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class FaceRegistrationRoutingModule { }